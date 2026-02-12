> 컨텍스트 객체 배달을 안전하게 하는이유는?                                                                                                   
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ ContextHolder 클래스에서 getApplicationContext 메서드를 동기화(synchronized) 처리한 이유, 즉 "배달을 안전하게" 해야 하는 이유는 크게 객체
생성의 원자성(Atomicity) 때문입니다.


1. Lazy Initialization (지연 초기화) 상황
   만약 context가 처음부터 만들어져 있는 게 아니라, "누가 달라고 할 때 처음 만든다"는 방식이라면 엄청난 문제가 생깁니다.


1 // 동기화 없는 지연 초기화 (위험!)
2 public static ApplicationContext getApplicationContext() {
3     if (context == null) {
4         // 스레드 A, B 동시 진입!
5         context = new ApplicationContext(); // 두 번 생성됨!
6     }
7     return context; // A는 1번 객체, B는 2번 객체 가져감
8 }
* 문제: 싱글톤(Singleton) 패턴이 깨집니다. 서버 전체에서 딱 하나만 있어야 하는 Context가 두 개 생겨서 데이터가 따로 놀게 됩니다.
* 해결: synchronized를 걸어서 "한 번에 한 놈만 들어와서 검사하고 만들어라"고 줄을 세워야 합니다.

2. 현재 코드 (static final) 상황
   하지만 작성해주신 코드는 조금 다릅니다.


1 private static final Context context = new ApplicationContext(); // 이미 만들어짐! (Eager Initialization)
* 상황: 클래스가 로딩될 때 JVM이 알아서 딱 한 번만 만들어서 넣어줍니다.
* 결론: 이 경우에는 사실 `synchronized`가 전혀 필요 없습니다.
    * 이미 안전하게 만들어져 있고, 읽기만 하는(return context) 코드라서 동시성 문제가 없습니다.
    * 오히려 synchronized 때문에 성능만 (아주 미세하게) 나빠질 뿐입니다.


요약
* 지연 초기화(`if (context == null)`)를 쓴다면: synchronized 필수 (싱글톤 깨짐 방지)
* 즉시 초기화(`static final ... = new ...`)를 쓴다면: synchronized 불필요 (이미 안전함)


작성된 코드는 후자이므로, 굳이 동기화를 안 해도 되지만 "혹시 나중에 지연 초기화로 바꿀 수도 있으니 안전하게 박아두자"는 의도였거나, 단순히
관습적으로 붙인 것으로 보입니다.

> ConcurrentMap<String, Object>에대해 설명해줘                                                                                                
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ ConcurrentHashMap(ConcurrentMap의 구현체)은 멀티스레드 환경에서 안전하게(Thread-safe) 데이터를 넣고 뺄 수 있도록 설계된 특별한 맵(Map)입니다.

일반 HashMap이나 Hashtable과는 다음과 같은 결정적인 차이가 있습니다.


1. HashMap (동기화 X)
* 특징: 빠르지만, 여러 스레드가 동시에 put을 하면 내부 구조가 망가지거나 무한 루프에 빠져버립니다.
* 비유: 문 없는 공중화장실. (동시에 여러 명이 들어와서 난리 남)


2. Hashtable / SynchronizedMap (전체 잠금)
* 특징: 안전하지만, 한 번에 딱 한 스레드만 사용할 수 있습니다.
* 비유: 문 하나 달린 화장실. (한 명이 들어가면 나머지는 밖에서 줄 서야 함)
* 단점: 성능이 매우 느립니다. 읽기 작업(get)조차도 줄을 서야 합니다.


3. ConcurrentHashMap (부분 잠금 / 분할 잠금)
* 특징: 안전하면서도 매우 빠릅니다.
* 비결:
    1. 세분화된 잠금 (Segment Lock / Striped Locking): 맵을 여러 구역(Bucket)으로 쪼개서, 각 구역마다 별도의 자물쇠를 채웁니다.
    2. 동시 접근 허용: 스레드 A가 1번 구역에 데이터를 넣고 있어도, 스레드 B는 2번 구역에 데이터를 자유롭게 넣을 수 있습니다.
    3. 읽기 무제한 (Wait-free Read): 읽기 작업(get)에는 아예 락을 걸지 않습니다. (쓰기 작업 중이라도 읽을 수 있음)
* 비유: 칸막이가 여러 개 있는 대형 화장실. (각 칸마다 자물쇠가 따로 있어서 병목 현상이 거의 없음)


요약
ApplicationContext처럼 여러 스레드가 빈번하게 데이터를 읽고 써야 하는 공유 저장소에는 `ConcurrentHashMap`이 필수입니다.
* 동시성(Concurrency): 여러 스레드가 동시에 작업 가능.
* 성능(Performance): 락 대기 시간이 거의 없음.
* 안전성(Thread-Safety): 데이터 꼬임 방지.

> context 구조가 싱글톤 구조라고했지? 싱글톤 구조에대해 설명                                                                                  
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 네, 맞습니다. ContextHolder는 ApplicationContext라는 객체를 싱글톤(Singleton) 패턴으로 관리하고 있습니다.


싱글톤(Singleton) 패턴이란?
"전체 프로그램에서 특정 클래스의 인스턴스(객체)를 딱 하나만 만들어서, 어디서든 그놈 하나만 돌려쓰게 만드는 디자인 패턴"입니다.


왜 쓸까요? (목적)
1. 데이터 공유: Context는 "웹 서버의 전역 게시판" 같은 역할을 합니다.
    * 스레드 A가 "접속자 수 +1"이라고 기록하면, 스레드 B도 그 기록을 볼 수 있어야 합니다.
    * 객체가 여러 개면 서로 다른 수첩에 적는 꼴이라 공유가 안 됩니다. 하나여야만 합니다.
2. 리소스 절약: ApplicationContext가 엄청 크고 무거운 객체라면, 요청 올 때마다 만드는 건 낭비입니다. 하나 만들어두고 재사용하는 게
   이득입니다.

구현 방법 (ContextHolder 분석)


    1 public class ContextHolder {
    2     // 1. 자기 자신(또는 관리할 객체)을 static 변수로 가짐
    3     // static이므로 프로그램 시작할 때 딱 한 번 만들어지고 메모리에 고정됨.
    4     private static final Context context = new ApplicationContext();
    5
    6     // 2. 생성자를 private으로 막음
    7     // 외부에서 new ContextHolder()를 절대 못 하게 차단!
    8     private ContextHolder() {}
    9
10     // 3. 오직 이 메서드를 통해서만 접근 허용
11     // 항상 위에서 만들어둔 그 '유일한 context'만 리턴함.
12     public static ApplicationContext getApplicationContext() {
13         return (ApplicationContext) context;
14     }
15 }


요약
* 하나만 존재함: new를 여러 번 해도 새로운 게 안 만들어짐.
* 모두가 공유함: 어디서 호출하든 항상 같은 메모리 주소의 객체를 받음.
* 웹 서버에서의 역할: 모든 요청(스레드)들이 공통으로 데이터를 읽고 쓸 수 있는 중앙 광장 역할을 함.

> if(!ResponseUtils.isExist(httpRequest.getRequestURI())) {                                                                                   
httpService = (HttpService) context.getAttribute(ResponseUtils.DEFAULT_404);                                                    
} else {                                                                                                                            
try {                                                                                                                           
httpService = (HttpService) context.getAttribute(httpRequest.getRequestURI());                                              
} catch (ObjectNotFoundException e) {                                                                                           
httpService = (NotFoundHttpService) context.getAttribute(ResponseUtils.DEFAULT_404);                                        
}                                                                                                                               
} 여길보면 HttpService로 캐스팅해오잖아 getAttribute를 파라미터로 보내면 거기서 구체적으로 NotFoundHttpService 등을 가져올텐데      
어차피 HttpService 인터페이스를 구현하거기 때문에 근데 이걸 개발자가 코드 구조를 알아야하는 인지적 비용이 들잖아 이게 실제로 도움이 되는지  
그저 규칙이 있으니까 이렇게 쓴다를 벗어나고 싶어서 드는 의문이야                                                                            
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 이것은 "의존성 주입(DI)과 설정의 분리"에 대한 아주 깊이 있는 질문입니다.


질문자님의 의문:
> "어차피 NotFoundHttpService인 거 아는데, 왜 굳이 Context에 넣었다가 HttpService로 캐스팅해서 꺼내 써? 그냥 new NotFoundHttpService() 하면
직관적이고 빠르잖아?"


이 방식이 주는 진짜 이득은 다음과 같습니다.


1. 코드 변경 없이 동작을 바꿀 수 있음 (유연성)
   만약 나중에 NotFoundHttpService가 아니라, 훨씬 더 멋진 SuperFancyNotFoundService를 만들어서 쓰고 싶다고 가정해 봅시다.


* `new`를 직접 쓴 경우:
    * HttpJob.java 파일을 열어서 new NotFoundHttpService()를 new SuperFancyNotFoundService()로 고쳐야 합니다. 비즈니스 로직 코드를 수정해야
      합니다.


* `Context`에서 꺼내 쓰는 경우:
    * HttpJob.java는 건드릴 필요가 없습니다. (어차피 "/404.html" 키로 달라고 하니까)
    * SimpleHttpServer.java (설정 파일 역할)에서 context.setAttribute("/404.html", new SuperFancyNotFoundService()) 한 줄만 바꾸면 됩니다.


결론: 로직(HttpJob)과 설정(SimpleHttpServer)을 분리하여, 부품을 갈아끼우기 쉽게 만들기 위함입니다.


2. 싱글톤 효과 (메모리 절약)
* `new` 사용: 요청이 10,000번 들어오면 NotFoundHttpService 객체도 10,000번 생성되었다가 버려집니다. (GC 부하)
* `Context` 사용: 처음에 딱 한 번 만들어둔 객체를 10,000번 재사용합니다.


3. 인지적 비용 vs 구조적 이득
   질문자님 말씀대로 "이 키에는 어떤 객체가 들어있지?"를 알아야 하는 인지적 비용이 발생하는 것은 맞습니다. 이것이 이 패턴의 단점입니다.


하지만 소프트웨어 공학에서는 "변경에 닫혀 있고 확장에 열려 있는(OCP)" 구조를 만들기 위해, 이 정도의 인지적 비용은 "건강한 복잡도"로
받아들입니다.


요약
지금은 코드가 작아서 "굳이?" 싶겠지만, 프로젝트가 커져서 서비스 객체들이 서로 복잡하게 얽히고설킬 때 "객체 관리소(Context)"에서 꺼내 쓰는
방식은 코드를 뜯어고치지 않고도 시스템을 변경/확장할 수 있게 해주는 강력한 무기가 됩니다. (이게 바로 스프링 프레임워크의 핵심 원리입니다!)

▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀
> 이게 그러면 여러개의 스레드가 접근해서 이 service를 실행하는데 따로 new로 객체 생성해서 하는거 대비 이걸로 해서 막 객체부족현상 이런게      
생기는건 아니야?                                                                                                                            
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ "객체 부족 현상"은 절대 생기지 않습니다. 오히려 그 반대입니다.


1. 객체는 "읽기 전용 도구"입니다.
   IndexHttpService 같은 서비스 객체들은 보통 상태(State, 멤버 변수)를 가지지 않고, 메서드(doGet)만 제공하는 Stateless(무상태) 객체로
   설계합니다.


* 비유: "가위"
    * new 방식: 종이 자를 때마다 새 가위를 사서 쓰고 버림.
    * Context 방식: 사무실 공용 책상에 가위 하나(IndexHttpService)를 끈으로 묶어둠.
    * 동시 사용: 100명이 동시에 와서 그 가위를 쓸 수 있나요?
        * 현실 세계: 불가능 (물리적 제약)
        * 소프트웨어 세계: 완전 가능! (메서드 코드는 메모리에 한 번 로딩되면 여러 스레드가 동시에 읽어서 실행할 수 있음)


2. 동시성 문제 (Concurrency Issue)
   단, 조건이 있습니다. 그 서비스 객체 안에 "공유되는 변수(멤버 변수)"가 없어야 합니다.


1 public class UnsafeService {
2     private int count = 0; // 위험! 멤버 변수
3     
4     public void doGet(...) {
5         count++; // 여러 스레드가 동시에 이걸 건드리면 꼬임!
6     }
7 }
위와 같이 멤버 변수를 수정하는 로직이 있다면 Context 방식(싱글톤)은 위험합니다.
하지만 현재 작성하신 IndexHttpService 등은 내부에서 지역 변수만 쓰고 있으므로, 객체 하나를 100만 개의 스레드가 동시에 공유해서 써도 아무런
문제가 없고, 줄을 설 필요도 없으며, 부족하지도 않습니다.


요약
* new 방식: 메모리 낭비 (객체 생성/삭제 반복)
* Context 방식: 메모리 효율적 & 성능 좋음 (하나로 돌려씀)
* 주의: 서비스 객체 안에다가 값을 저장(private int userCount;)하지만 않으면 됩니다. (Stateless 설계 필수)

▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀
> 지금 하는 쓰는 이 service객체들의 doGet매서드는 단순히 클라이언트들에게 string 문자 만들어서 버퍼에 써주는 역할만 하는거지? 그 가위 동시에  
여러 스레드가 쓰는게 그걸 말하는거고                                                                                                        
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 맞습니다. 정확하게 이해하셨습니다!


현재 doGet 메서드들이 하는 일은 다음과 같습니다:
1. 입력: HttpRequest (너에게 줄 종이)
2. 도구: ResponseUtils (가위, 풀)
3. 작업: 종이를 오려서(getParameter) 내용을 만들고(String), 풀칠해서 봉투(HttpResponse)에 담아준다.


이 과정에서 가위(`IndexHttpService`) 자체의 상태는 변하지 않습니다. (날이 무뎌지거나 끈적해지지 않음)
따라서 100명이 동시에 똑같은 가위 하나를 잡고 각자 자기 종이(HttpRequest)를 자르는 것이 가능합니다.


이것이 바로 Stateless(무상태) 서비스 객체의 핵심이자, 스프링 같은 프레임워크가 싱글톤 빈(Bean)으로 모든 요청을 처리할 수 있는 이유입니다.

> 멤버변수 안쓰고 해당 클래스의 전역변수로 한다음 동기화해서 쓰는경우면 이것도 싱글톤 쓸수있지?                                               
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 네, 가능합니다! 하지만 매우 신중하게 설계해야 합니다.


싱글톤 객체(서비스)에서 전역 변수(Static 변수나 멤버 변수)를 쓰고 싶다면, 동기화(Synchronization) 처리를 완벽하게 해줘야만 안전하게 쓸 수
있습니다.


예시: 방문자 수 카운터 (CounterUtils 같은 경우)


    1 public class IndexHttpService {
    2     // 전역 변수 (모든 스레드가 공유)
    3     private static int totalVisitors = 0; 
    4     // 또는 멤버 변수 (싱글톤이라 어차피 공유됨)
    5     private int instanceVisitors = 0;
    6
    7     public void doGet(...) {
    8         // 위험한 코드!
    9         // totalVisitors++; 
10         
11         // 안전한 코드 (동기화 사용)
12         synchronized (this) {
13             totalVisitors++;
14         }
15         
16         // 더 좋은 코드 (Atomic 사용)
17         // AtomicInteger 등을 쓰면 락 없이도 안전함
18     }
19 }


주의할 점 (병목 현상)
* 동기화(synchronized)를 걸면 안전해지긴 하지만, 줄 서기(Blocking)가 발생합니다.
* 100명이 동시에 가위를 쓰려고 하는데, "카운터기 누를 때는 한 명씩만 눌러!"라고 통제하는 꼴입니다.
* 이 "카운터 누르는 시간"이 길어지면 전체 성능이 뚝 떨어질 수 있습니다.


결론:
전역 변수나 멤버 변수를 써도 되지만, 반드시 `synchronized`나 `Atomic` 클래스 등으로 동기화를 해야 하며, 싱글톤 패턴과 함께 사용할 수
있습니다. (다만 성능 저하를 주의해야 함)

▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀
> 방금 준 예시안에 doGet() 매서드 안에 synchronized하면 나머지 객체들은 어디서 blocking 되는거지?                                             
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ synchronized가 걸린 블록({ ... })에 먼저 진입한 스레드가 일을 끝내고 나올 때까지, 다른 모든 스레드들은 그 블록 입구(진입점) 앞에서 대기
상태(BLOCKED)로 멈춰 서게 됩니다.


예시 상황


    1 public class IndexHttpService {
    2     private int counter = 0;
    3
    4     public void doGet(...) {
    5         // 1. 여기까지는 100명이 동시에 와서 작업 가능 (비동기)
    6         String html = ...; 
    7
    8         // 2. 동기화 블록 (병목 구간)
    9         synchronized(this) { 
10             counter++; // 오직 1명만 들어올 수 있음!
11             // 99명은 여기서 멈춰 서서 기다림 (BLOCKED)
12         }
13
14         // 3. 다시 100명이 동시에 작업 가능 (비동기)
15         writer.write(html);
16     }
17 }


블로킹 지점
* 스레드 A: synchronized 블록 진입 -> counter++ 수행 중. (문 닫고 작업)
* 스레드 B, C, D...: synchronized(this) 줄 바로 앞까지 와서 멈춤.
    * 운영체제가 "야, A 아직 안 끝났어. 너네 잠깐 자고 있어" 하고 재워버림(BLOCKED 상태).
* 스레드 A 탈출: 블록을 빠져나오면(}) 문을 염.
* 운영체제: "자, 다음 분 들어오세요!" 하고 B를 깨워서 들여보냄.


영향
* doGet 메서드 전체가 아니라 `synchronized` 블록 내부 코드만 순차 실행됩니다.
* 만약 이 블록 안에 시간이 오래 걸리는 작업(DB 조회, 파일 쓰기 등)을 넣으면, 나머지 스레드들이 다 거기서 막혀서 전체 서버가 느려지는 심각한
  성능 저하가 발생합니다.
* 그래서 동기화 블록은 최대한 짧게(Critical Section 최소화) 잡아야 합니다.

> index.html에서 count값을 표시하는데 이거는 무엇을 의미하는거야? 뭘 카운트 하는거지 보면 doGet매서드가 호출될때마다 카운트가 늘어나는데      
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ IndexHttpService의 doGet에서 CounterUtils.increaseAndGet()을 호출하여 증가시키는 count 값은 "전체 웹 서버의 총 방문자 수(Request Count)"를
의미합니다.


1. 전역 카운터 (Global Counter)
* CounterUtils는 싱글톤(Context)에 저장된 값을 공유합니다.
* 따라서 어떤 브라우저에서, 누가 접속하든 상관없이 요청이 들어올 때마다 +1씩 올라갑니다.


2. 의미
* 서버가 켜진 이후 총 몇 번의 요청을 처리했는지 보여주는 지표입니다.
* IndexHttpService 뿐만 아니라 InfoHttpService 등 다른 곳에서도 CounterUtils를 쓴다면, 모든 페이지 조회 수의 합이 될 것입니다.


3. 동작 방식
1. 사용자가 /index.html 접속 -> doGet 실행 -> count 1 증가 -> 화면에 "방문자 수: 1" 표시
2. 사용자가 F5(새로고침) -> doGet 실행 -> count 1 증가 -> "방문자 수: 2"
3. 다른 사용자가 접속 -> doGet 실행 -> count 1 증가 -> "방문자 수: 3"


결론: 아주 단순한 "서버 전체 누적 조회수 카운터" 기능입니다.

> Context 인터페이스를 구현한게 ApllicationContext인데 보통 Context context = new ApllicationContext()하면 context는 인터페이스에 선언된      
매서드들만 쓸수있잖아 근데 오버라이드 한거보면 nameCheck(name) 등도 안에 들어간단말이야 이게 간섭안되고 어떻게 가능한건지                   
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
╭─────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────╮
│ ✓  ReadFile src/.../http/context/Context.java                                                                                               │
│                                                                                                                                             │
│                                                                                                                                             │
│ ✓  ReadFile src/.../ApplicationContext.java                                                                                                 │
│                                                                                                                                             │
╰─────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────╯
✦ 질문의 핵심은 "인터페이스 타입 변수(`Context`)로 메서드를 호출했는데, 어떻게 인터페이스에 없는 `nameCheck()` 같은 내부 로직이 실행되는가?"에
대한 것이군요.


이것은 자바 객체지향의 "캡슐화(Encapsulation)"와 "내부 구현 은닉" 덕분입니다.


1. 외부 vs 내부
* 외부(Caller): Context context 변수를 쓰는 쪽입니다. 이들은 인터페이스에 정의된 setAttribute, getAttribute만 볼 수 있고, 이것만 호출할 수
  있습니다.
* 내부(Implementation): ApplicationContext 클래스 안쪽입니다. 여기에는 nameCheck 같은 도우미(Helper) 메서드들이 private으로 숨어있습니다.

2. 호출 흐름


1 // 외부에서 호출
2 context.setAttribute("key", value);


1. 진입: 자바는 ApplicationContext의 setAttribute 메서드를 실행하러 들어갑니다.
2. 내부 동작: setAttribute 메서드 안쪽 코드를 보니 nameCheck(name)를 호출하고 있습니다.
3. 실행: nameCheck는 ApplicationContext 자기 자신의 메서드이므로 당연히 호출할 수 있습니다.
4. 복귀: 체크가 끝나면 다시 setAttribute의 나머지 코드를 실행하고 끝납니다.


3. 결론
* context.nameCheck(...) 처럼 밖에서 직접 호출하는 것은 불가능합니다. (인터페이스에도 없고, private이라서)
* 하지만 setAttribute 같은 공개 메서드(Public) 내부에서 자기 식구끼리(`private`) 호출하는 건 당연히 가능합니다.


즉, "인터페이스 메서드를 실행하는 도중에 내부적으로 몰래 다녀오는 것"이므로 간섭 없이 완벽하게 동작하는 것입니다. 이것이 객체지향의
묘미입니다! (밖에서는 "저 안에서 무슨 일이 일어나는지 난 몰라, 그냥 저장만 해줘"라고 맡기는 것이죠.)

> class ApplicationContextTest {                                                                                                              
@BeforeEach                                                                                                                             
void setUp(){                                                                                                                           
Context context = ContextHolder.getApplicationContext();                                                                            
//TODO#101 context에 indexHttpService를 등록 합니다.                                                                                
//name : indexHttpService, object: new IndexHttpService()                                                                           
context.setAttribute("indexHttpService", new IndexHttpService());                                                                   
}

       @Test                                                                                                                                   
       @Order(1)                                                                                                                               
       void setAttribute1() {                                                                                                                  
           Context context = ContextHolder.getApplicationContext();                                                                            
           context.setAttribute("name",new Object());                                                                                          
                                                                                                                                               
           //TODO#102 context에 "name"에 해당되는 객체가 존재하는지 검증 합니다.                                                               
                                                                                                                                               
           Assertions.assertNotNull(context.getAttribute("name"));                                                                             
       } 이런식으로 ApllicationContextTest를 하는데 setAttribute()를 테스트하기위해 안에 구현된 아직 테스트 안한 getAttribute 등을 써도 되는지 
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
╭─────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────╮
│ ✓  ReadManyFiles Will attempt to read and concatenate files using patterns:                                                                 │
│                                                                                                                                             │
│ ReadManyFiles Result (Target Dir: /Users/chosun-nhn12/Documents/simple-http-server-exercise)                                                │
│                                                                                                                                             │
│ Successfully read and concatenated content from 1 file(s).                                                                                  │
│                                                                                                                                             │
│ Processed Files:                                                                                                                            │
│  - src/test/java/com/nhnacademy/http/context/ApplicationContextTest.java                                                                    │
╰─────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────╯
Responding with gemini-3-pro-preview
✦ 네, 써도 됩니다! 아니, 써야만 합니다.


이것은 단위 테스트의 딜레마 중 하나인데, setAttribute가 "잘 넣었는지" 확인하려면 다음 두 가지 방법밖에 없습니다.


1. Getter 사용: getAttribute로 꺼내서 확인한다. (상태 검증)
2. 내부 까보기: 리플렉션(Reflection)으로 private Map을 억지로 열어서 확인한다.


왜 Getter를 써도 되는가?
* 블랙박스 테스트: 우리는 ApplicationContext를 "넣으면 나오는 상자"로 취급합니다. 넣은 게 잘 나오면 "넣는 기능(set)도 정상이고, 꺼내는
  기능(get)도 정상이구나"라고 판단하는 것이 일반적입니다.
* 상호 의존성: 만약 getAttribute가 고장 났다면 setAttribute 테스트도 실패하겠지만, 그건 getAttribute 테스트(Order 5, 6)에서 원인을 밝혀낼 수
  있습니다.


더 좋은 방법이 있을까?
만약 getAttribute를 믿지 못하겠다면, 리플렉션을 사용해서 내부 맵(objectMap)을 직접 검사하는 방법도 있습니다.

1 // ReflectionUtils 등을 이용해서 objectMap 필드를 가져옴
2 Map internalMap = ReflectionTestUtils.getField(context, "objectMap");
3 assertTrue(internalMap.containsKey("name"));


하지만 보통은 너무 복잡해지기 때문에, "Getter도 정상 동작한다고 가정하고(또는 Getter 테스트가 따로 있으니 믿고)" 사용하여 테스트하는 것이
실무적인 관례입니다.


결론: 작성하신 assertNotNull(context.getAttribute("name")); 코드는 아주 표준적이고 올바른 테스트 코드입니다.


> 동일하게 테스트 getAttribute1에서 @Order(5)가 무슨뜻인지하고 infoHttpService하고 context.getAttribute하고 비교하고 있는데 보통 캐스팅을     
해주었었는데 왜 저기 assertEquals에서는 따로 캐스팅해주지 않아도 저렇게 비교가 되는건지                                                     
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 두 가지 질문에 대해 명쾌하게 설명해 드리겠습니다.


1. @Order(5)의 의미
   JUnit 5의 기능으로, "테스트 실행 순서"를 지정하는 애너테이션입니다.
* 보통 단위 테스트는 순서가 보장되지 않습니다. (막 섞여서 실행됨)
* 하지만 ApplicationContextTest처럼 상태가 유지되는(static ContextHolder 사용) 테스트에서는 앞의 테스트가 뒤에 영향을 줄 수 있습니다.
* @TestMethodOrder(MethodOrderer.OrderAnnotation.class)를 클래스 위에 붙이고, 각 메서드에 @Order(숫자)를 붙이면 1번 -> 2번 -> 3번...
  순서대로 실행해줍니다.


2. 캐스팅 없이 assertEquals가 되는 이유
   Assertions.assertEquals(expected, actual) 메서드의 시그니처(정의)를 보면 답이 나옵니다.

1 // JUnit 5 Assertions 클래스 내부
2 public static void assertEquals(Object expected, Object actual) { ... }


* 다형성(Polymorphism): 이 메서드는 파라미터로 Object 타입을 받습니다. 자바의 모든 객체는 Object의 자식이므로, InfoHttpService든 String이든
  뭐든 다 들어갈 수 있습니다.
* 비교 원리: 내부적으로 expected.equals(actual)을 호출합니다.
    * Object.equals() 메서드는 타입을 따지지 않고 호출할 수 있습니다.
    * 따라서 context.getAttribute(...)가 Object 타입을 리턴해도, 굳이 InfoHttpService로 캐스팅하지 않아도 equals 비교를 하는 데는 아무런
      문제가 없습니다.


단, 주의할 점:
만약 infoHttpService.someMethod()를 호출해서 그 결과를 비교하고 싶다면, 그때는 반드시 캐스팅을 해야 합니다. 지금은 "객체 그 자체(주소값)"가
같은지만 비교하니까 캐스팅이 필요 없는 것입니다.

▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀
> 주소가 같아서 equals가 테스트된거라고? 원래 내용비교잖아                                                                                    
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 맞습니다. 원래 equals()는 내용 비교(동등성, Equality)를 위해 만들어진 메서드가 맞습니다.


하지만 여기서 중요한 함정(기본값)이 있습니다.


1. InfoHttpService의 equals() 구현 여부
   작성하신 InfoHttpService 클래스 코드를 다시 볼까요? 아마 equals() 메서드를 오버라이딩(재정의)하지 않으셨을 겁니다.


2. 기본 Object.equals() 동작
   만약 개발자가 equals()를 직접 구현하지 않았다면, 자바의 최상위 부모인 Object 클래스의 equals()가 실행됩니다.


1 // java.lang.Object 클래스
2 public boolean equals(Object obj) {
3     return (this == obj); // ★★★ 주소값 비교 (동일성, Identity) ★★★
4 }
충격적이죠? 기본값은 내용 비교가 아니라 주소값 비교(`==`)입니다.

3. 왜 테스트가 통과했나?


1 InfoHttpService infoHttpService = new InfoHttpService();
2 context.setAttribute("infoHttpService", infoHttpService);
3 // ...
4 assertEquals(infoHttpService, context.getAttribute("infoHttpService"));
* infoHttpService 변수에 있는 객체를 context 맵에 넣었다가 그대로 다시 꺼내왔습니다.
* 같은 객체(Same Instance)이므로 메모리 주소가 당연히 같습니다.
* 그래서 equals()를 오버라이딩 안 했어도 true가 나온 것입니다.

4. 만약 new를 또 했다면?


1 context.setAttribute("key", new InfoHttpService());
2 // ...
3 assertEquals(new InfoHttpService(), context.getAttribute("key"));
* 이 경우에는 테스트 실패합니다!
* 내용물은 같아 보이지만(InfoHttpService 껍데기), 서로 다른 주소를 가진 두 개의 객체이기 때문입니다. 이때 성공시키려면 InfoHttpService
  클래스에 equals()를 구현해줘야 합니다.

▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀
> InfoHttpService에서 equals 이용하여 뒤에 actual 하고 각각 필드값 대조시키게 하는게 assertEquals역할이야?                                    
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 네, 맞습니다!


assertEquals(expected, actual)는 내부적으로 expected.equals(actual)을 호출합니다.
따라서 InfoHttpService 클래스 안에 equals() 메서드를 어떻게 구현하느냐에 따라 비교 방식이 달라집니다.


1. equals 구현 안 했을 때 (기본)
* assertEquals는 단순히 "이 두 변수가 메모리 상의 똑같은 객체를 가리키는가?" (주소값 비교)만 확인합니다.


2. equals 구현 했을 때 (권장)
* InfoHttpService 안에 equals를 오버라이딩해서, "필드값(이름, 나이 등)이 모두 같으면 같은 녀석으로 쳐주자"라고 코드를 짜 놓으면,
  assertEquals는 그 로직을 따라서 내용 비교를 수행합니다.


코드 예시


    1 // InfoHttpService.java
    2 @Override
    3 public boolean equals(Object o) {
    4     if (this == o) return true;
    5     if (o == null || getClass() != o.getClass()) return false;
    6     InfoHttpService that = (InfoHttpService) o;
    7     // 필드값 하나하나 비교!
    8     return Objects.equals(this.name, that.name) && 
    9            this.age == that.age;
10 }
이렇게 해두면 assertEquals(new Info("A", 10), new Info("A", 10))이 성공하게 됩니다. (주소가 달라도 내용은 같으니까!)

> void sharedContextHolder() throws InterruptedException {                                                                                    
Thread thread1 = new Thread(()->{                                                                                                   
//TODO#107 thread내에서 context에 counter 값을 10으로 설정 합니다.                                                              
Context context = ContextHolder.getApplicationContext();                                                                        
context.setAttribute("counter", 10);                                                                                            
});

           thread1.start();                                                                                                                    
           thread1.join();                                                                                                                     
                                                                                                                                               
           Thread thread2 = new Thread(()->{                                                                                                   
               //TODO#108 thread내에서 context에 counter = counter+1 후  context에 재 할당 합니다.                                             
               Context context = ContextHolder.getApplicationContext();                                                                        
               int counter = (int) context.getAttribute("counter");                                                                            
               counter = counter + 1;                                                                                                          
               context.setAttribute("counter", counter);                                                                                       
           }); 여기서 ConcurrentMap을 썼기에 스레드1이 먼저 10 저장하고 그다음 스레드2가 1를 늘리는 동기화가 일어난거지?                       
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 아니요, 절반만 맞습니다.


이 코드에서 thread1이 먼저 실행되고, 그다음에 thread2가 실행된 이유는 ConcurrentMap 덕분이 아니라 `thread1.join()` 덕분입니다.

1. 실행 순서 제어 (join())


1 thread1.start();
2 thread1.join(); // ★★★ 여기서 thread1이 끝날 때까지 메인 스레드가 멈춰 기다림! ★★★
* 이 join() 때문에 thread1이 counter에 10을 저장하는 작업을 완전히 끝낼 때까지 thread2는 태어나지도 못합니다.
* 즉, 완벽한 순차 실행(Serial Execution)이 보장된 상태입니다. 동시성(Concurrency) 상황이 아닙니다.


2. ConcurrentMap의 역할
* 만약 thread1.join()을 지우고 thread1.start(); thread2.start();를 했다면?
    * 두 스레드가 진짜로 동시에 달립니다.
    * 이때 ConcurrentMap은 "동시에 `put`을 해도 에러가 안 나고 데이터가 깨지지 않게" 해주는 역할만 합니다.
    * 하지만 thread2가 thread1이 넣은 10을 읽어서 +1을 할 수 있을지는 보장 못 합니다. (타이밍 문제: Race Condition)
        * 운 나쁘면 thread2가 먼저 실행돼서 counter가 없다고 에러 날 수도 있고,
        * thread1이 넣자마자 thread2가 읽을 수도 있습니다.


결론
지금 테스트가 성공하고 10 -> 11로 예쁘게 증가한 이유는 `join()`을 써서 스레드들을 한 줄로 줄 세워서 실행시켰기 때문입니다. ConcurrentMap은
그저 묵묵히 데이터를 받아줬을 뿐, 순서를 제어해주진 않았습니다.


