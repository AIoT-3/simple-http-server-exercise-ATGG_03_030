> ResponseUtils의 TODO#9가 이미 구현되어 있는데 class.getResourceAsStream 등이 이해가 안가 설명                                               
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ ResponseUtils의 tryGetBodyFromFile 메서드에 있는 class.getResourceAsStream(...) 코드는 자바 프로젝트에서 리소스 파일(HTML, 이미지, 설정 파일
등)을 읽어오는 표준적이고 안전한 방법입니다.


1. ResponseUtils.class
* 현재 실행 중인 클래스(ResponseUtils) 자체의 정보(설계도)를 담고 있는 객체입니다.
* 이 객체를 통해 "내 클래스가 있는 곳 근처에서 파일을 찾아줘"라고 부탁할 수 있습니다.


2. .getResourceAsStream(String path)
* 의미: "이 경로(path)에 있는 파일을 찾아서 빨대(Stream) 좀 꽂아줘."
* 특징:
    * Classpath 기준: 하드디스크의 절대 경로(C:\Users\...)가 아니라, 빌드된 클래스 파일들이 모여 있는 곳(Classpath)을 기준으로 찾습니다.
    * 메이븐(Maven) 프로젝트에서는 src/main/resources/ 폴더에 넣은 파일들이 빌드되면 target/classes/ 폴더(Classpath의 루트)로 복사됩니다.
    * 따라서 path가 /index.html이라면, 실제로는 src/main/resources/index.html을 찾아가게 됩니다.

3. 전체 흐름 해석


    1 // 1. 빨대 꽂기 (InputStream 얻기)
    2 InputStream inputStream = ResponseUtils.class.getResourceAsStream(filePath);
    3 // 예: filePath가 "/index.html"이면 resources 폴더의 index.html에 빨대를 꽂음.
    4
    5 // 2. 번역기 달기 (InputStreamReader)
    6 // 빨대(byte 단위)에서 나오는 0과 1을 "UTF-8" 규칙에 따라 글자(char)로 변환해줌.
    7 InputStreamReader reader = new InputStreamReader(inputStream, "UTF-8");
    8
    9 // 3. 버퍼 달기 (BufferedReader)
10 // 글자를 한 글자씩 읽으면 답답하니까, 덩어리째 읽어서(Buffer) 속도를 높이고
11 // readLine() 같이 편한 기능을 쓰기 위해 감싸줌.
12 BufferedReader br = new BufferedReader(reader);


왜 이렇게 쓸까? (장점)
* 이식성(Portability): 코드를 윈도우에서 짜든 맥에서 짜든, 나중에 JAR 파일로 압축해서 배포하든 상관없이 항상 똑같이 동작합니다. (파일 경로가
  /Users/chosun... 처럼 고정되어 있지 않으니까요.)
* JAR 내부 파일 읽기: 나중에 프로그램을 .jar 파일 하나로 압축했을 때, 일반적인 new File(...) 방식으로는 압축 파일 속에 있는 index.html을 못
  읽습니다. 하지만 getResourceAsStream은 압축된 JAR 파일 속의 파일도 쏙 뽑아서 읽을 수 있습니다.


요약
"프로젝트의 `resources` 폴더 안에 있는 파일을, 운영체제나 배포 환경(JAR)에 상관없이 안전하게 꺼내 읽기 위한 마법의 주문"이라고 이해하시면
됩니다.

> TODO#13 보면 client와 연결종료라고했는데 스레드풀환경에서 진행하잖아 여기서 클라이언트 연결 끊으면 체인 끊겨서 다른곳도 끊기고 그러는거     
아니야?                                                                                                                                     
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 아주 예리하고 좋은 질문입니다! 스레드 풀 환경에서 "연결을 끊는다"는 것이 어떤 의미인지 명확히 이해해야 합니다.


결론부터 말씀드리면, 여기서 `client.close()`를 해도 스레드 풀이나 다른 연결에는 전혀 지장이 없습니다.


이유 1: Socket과 Thread는 별개입니다.


* Thread (일꾼): 스레드 풀에 사는 직원입니다. 이 직원은 HttpJob이라는 업무를 하나 받아서 처리합니다.
* Socket (전화기): 손님(Client)과 연결된 1:1 통신선입니다.
* 상황:
  1. 직원(Thread)이 업무(Job)를 받습니다. "이 전화기(Socket)로 손님 응대해라."
  2. 직원은 응대를 마치고(execute 끝), 전화기(Socket)를 끊습니다(close).
  3. 중요: 전화를 끊는다고 직원이 죽거나 퇴사하지 않습니다. 직원은 "아, 이 손님 끝났네. 다음 업무 주세요" 하고 스레드 풀로 복귀합니다.


이유 2: HTTP 1.0의 특징 (Stateless / Short-lived)
현재 구현하고 있는 서버는 간단한 구조라 HTTP 1.0 스타일을 따르고 있습니다.
* HTTP 1.0: 요청 1개 -> 응답 1개 -> 연결 끊음 (Close). (매번 전화를 끊고 다시 걸어야 함)
* 따라서 TODO#13에서 client.close()를 하는 것은 "이번 통화 끝났으니 끊겠습니다"라는 정상적인 종료 절차입니다.


만약 안 끊으면? (리소스 누수)
오히려 close()를 안 하면 큰일 납니다.
* 서버 쪽에는 "통화 중"인 전화기(Socket)가 계속 쌓입니다.
* 운영체제는 열 수 있는 파일/소켓 개수에 제한(File Descriptor Limit)이 있어서, 어느 순간 "더 이상 연결 못 받음" 상태가 되어 서버가 멈춥니다.


요약
client.close()는 "해당 손님과의 1:1 연결"만 끊는 것이지, 서버의 스레드나 다른 손님과의 연결을 끊는 게 아닙니다. 안심하고 끊으셔도 됩니다!
(오히려 꼭 끊어야 합니다.)

▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀
> 그럼 평소에 소켓 끊으면 소켓체인으로 끊긴다고 주의하라는건 어떤 예시에서 그러는거야?                                                        
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ "소켓을 끊으면 체인으로 다 끊긴다"고 주의하라는 이야기는 보통 스트림(Stream)의 의존 관계를 말하는 경우가 많습니다.


1. 스트림 체이닝 (Stream Chaining)
   자바 I/O에서는 기능을 확장하기 위해 스트림을 겹겹이 감쌉니다.


1 // 1. 소켓에서 1차원 빨대를 뽑음
2 InputStream is = socket.getInputStream();
3
4 // 2. 글자로 변환하는 필터를 끼움
5 InputStreamReader isr = new InputStreamReader(is);
6
7 // 3. 버퍼링 기능을 덧씌움 (가장 바깥쪽)
8 BufferedReader br = new BufferedReader(isr);

2. "가장 바깥쪽을 닫으면 안쪽도 다 닫힌다"
   이것이 주의사항의 핵심입니다.


* 만약 br.close()를 호출하면? -> isr.close()가 호출되고 -> 결국 `is.close()`(소켓의 스트림)까지 자동으로 호출되어 소켓 연결이 끊어집니다.
* 주의할 상황:
  * "나는 BufferedReader만 다 썼으니까 이것만 닫고, 소켓은 계속 살려서 쓰고 싶은데?"
  * 이때 br.close()를 해버리면 소켓까지 덩달아 죽어버려서 더 이상 통신을 못 하게 됩니다.


3. 예시: 입/출력을 따로따로 닫고 싶을 때 (Half-close)
   소켓은 입력(InputStream)과 출력(OutputStream) 두 가지 통로가 있습니다.


* 실수: "출력 다 했으니 BufferedWriter 닫아야지" 하고 bw.close() 호출.
* 결과: 소켓 전체가 닫혀버려서, 아직 클라이언트가 보내고 있는 데이터를 못 받게 됨(InputStream도 같이 죽음).
* 해결: 소켓 전체를 닫지 말고 socket.shutdownOutput() 같은 메서드를 써서 출력 문만 살짝 닫아야 합니다.


작성자님 코드의 경우
현재 HttpJob의 마지막(TODO#13)은 "모든 대화가 끝난 상황"입니다. 입력도 다 받았고, 출력도 다 보냈습니다.
그러니 여기서는 스트림이 닫히든 소켓이 닫히든 "어차피 다 끝낼 거니까 싹 다 닫혀도 상관없음(오히려 좋음)"입니다.


요약: "체인으로 끊긴다"는 걱정은 "아직 연결을 유지해야 하는데 실수로 보조 스트림을 닫아서 원본 소켓까지 날려먹는 경우"를 조심하라는 뜻입니다.
작업이 다 끝난 TODO#13에서는 해당되지 않습니다.

> 왜 이번 브랜치에서는 httpJob를 테스트하지 않을까?                                                                                           
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 이번 브랜치에서 HttpJob에 대한 단위 테스트 코드가 없는(또는 제공되지 않은) 이유는 몇 가지로 추측해볼 수 있습니다.


1. 통합 테스트 성격이 강함
   HttpJob의 execute() 메서드는 "요청 파싱(HttpRequestImpl)" + "파일 읽기(ResponseUtils)" + "응답 쓰기(HttpResponseImpl)" 등 여러 컴포넌트를
   조립해서 실행하는 오케스트레이션(지휘자) 역할을 합니다.
* 이미 HttpRequestImpl, ResponseUtils 등에 대한 단위 테스트가 꼼꼼하게 있다면, 이들을 단순히 순서대로 호출하는 HttpJob은 로직이 단순해서
  테스트 우선순위에서 밀렸을 수 있습니다.
* 보통 이런 클래스는 단위 테스트보다 실제 서버를 띄우고 curl 등을 날려보는 통합 테스트(Integration Test)나 E2E 테스트로 검증하는 것이 더
  효과적일 때가 많습니다.


2. 의존성 모킹(Mocking)의 복잡함
   HttpJob을 단위 테스트하려면 준비물이 너무 많이 필요합니다.
* 가짜 Socket 만들어야 함.
* 가짜 InputStream에 HTTP 요청 메시지(GET /...)를 바이트 배열로 넣어줘야 함.
* 가짜 OutputStream을 캡처해서 응답이 제대로 쓰였는지 확인해야 함.
* 파일 시스템 접근(ResponseUtils)도 가짜로 대체하거나 실제 파일을 준비해야 함.

-> "배보다 배꼽이 더 큰" 상황이 되어, 교육 과정상 "핵심 로직(파싱, 유틸) 테스트에 집중하고, 전체 흐름은 실행해서 확인하자"는 의도일 수
있습니다.


3. 과제/실습의 여백
   강사님이나 출제자가 "이 부분은 학생이 직접 통합 테스트를 해보거나, `main` 메서드로 실행해서 눈으로 확인해보세요"라고 남겨둔 영역일 수도
   있습니다. 실제로 WorkerThreadPool 로그(DEBUG ...)를 통해 동작을 확인하는 과정이 있었던 것처럼요.


결론
테스트가 필요 없어서가 아니라, "다른 부품들의 테스트가 확실하다면, 조립 과정은 실제 실행으로 검증하자"는 전략이거나, "복잡한 테스트 작성을
피하기 위해 생략된 것"으로 보입니다.


만약 불안하다면, HttpRequestImplTest처럼 Mockito를 이용해 HttpJobTest를 직접 만들어보는 것도 훌륭한 공부가 됩니다!

> 아니 한줄단위 검사가 아니라 입력한 내용의 코드들을 굳이 ResponseUtilsTest의 enum의 전역매서드를 이용해서 불러오는거잖아                     
이게 실용적이냐 그말이야                                                                                                                    
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 아, 제가 질문의 의도를 정확히 파악했습니다!


질문의 요지는 "`assertTrue(actual.contains("200"))` 처럼 하드코딩해서 검사하면 편한데, 굳이 `ResponseUtils.HttpStatus.OK.getCode()` 처럼
Enum이나 상수를 불러와서 비교하는 게 실용적인가?" 였군요.

결론: 네, 매우 실용적이고 "옳은 습관"입니다.


이유를 설명해 드릴게요.


1. 변경에 대한 방어력 (Refactoring Safety)
   지금은 OK가 200이지만, 만약 기획이 바뀌거나 라이브러리가 업데이트되어서 HttpStatus Enum의 내용이 변경된다면 어떻게 될까요? (물론 HTTP
   표준이라 바뀔 일은 거의 없지만, 일반적인 개발 상황을 가정해봅시다.)


* 하드코딩 (`"200"`): 실제 코드는 바뀌었는데 테스트 코드는 여전히 "200"을 찾고 있어서 테스트가 실패하거나, 반대로 거짓 양성(False
  Positive)이 될 수 있습니다. 일일이 찾아서 고쳐야 합니다.
* 상수 사용 (`HttpStatus.OK.getCode()`): Enum 값만 바꾸면 테스트 코드도 자동으로 변경된 값을 참조하므로, 테스트 코드를 수정할 필요가
  없습니다. "소스코드와 테스트 코드의 싱크(Sync)"가 자동으로 맞춰집니다.


2. "오타" 방지 (Type Safety)
* 하드코딩: 실수로 "20"이나 "OK " (공백 포함)라고 쳐도 컴파일러는 모릅니다. 테스트 돌려보고 나서야 "아차!" 합니다.
* 상수 사용: RespnoseUtils.HttpStatus.OK... 처럼 자동완성을 쓰면 오타를 낼 확률이 0%에 수렴합니다.


3. "의도"의 명확성 (Readability)
* assertTrue(actual.contains("200")): "왜 200을 찾지? 아, 성공 코드인가보네." (한 번 생각해야 함)
* assertTrue(actual.contains(String.valueOf(HttpStatus.OK.getCode()))): "아, OK 상태 코드가 포함되어 있는지 확인하는구나." (코드 자체가
  문서가 됨)


하지만 "너무 길다"는 단점?
맞습니다. ResponseUtils.HttpStatus.OK.getCode()는 좀 길긴 합니다.
그래서 실무에서는 보통 이렇게 Static Import를 써서 줄입니다.


1 import static com.nhnacademy.http.util.ResponseUtils.HttpStatus.*;
2
3 // ...
4
5 assertTrue(actual.contains(String.valueOf(OK.getCode())));
6 assertTrue(actual.contains(OK.getDesription()));


요약
지금 당장은 귀찮아 보여도, 상수(Enum)를 활용해서 테스트를 작성하는 것은 "유지보수하기 좋은 테스트"를 만드는 정석입니다. 잘하고 계신 겁니다!

> 현재 ResponseUtilsTest관례에 따라 ResponseUtils의 isExist를 좀 손봤어 리뷰해줘                                                              
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
╭─────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────╮
│ ✓  ReadFile src/.../util/ResponseUtils.java                                                                                                 │
│                                                                                                                                             │
╰─────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────╯
✦ 네, 수정한 isExist 코드를 확인했습니다.


1 public static boolean isExist(String filePath){
2     if(filePath.equals("/")){
3         return false;
4     } else if(filePath.equals("/index.html") || filePath.equals("/404.html")) {
5         URL url = ResponseUtils.class.getResource(filePath);
6         return Objects.nonNull(url);
7     }
8     return false;
9 }

이 구현에 대한 리뷰입니다.


1. 테스트는 통과하지만 확장성이 없습니다 (Hardcoding)
   ResponseUtilsTest의 요구사항(/, /favicon.ico는 false, /index.html은 true)만 딱 맞추기 위해 하드코딩(Hardcoding)을 하셨군요.


* 현재: /index.html이랑 /404.html만 파일로 취급하겠다.
* 문제: 만약 나중에 /style.css나 /logo.png 파일을 추가하면? isExist 코드를 또 수정해서 || filePath.equals("/style.css")를 추가해야 합니다.
* 파일 존재 여부 체크라는 함수 본연의 목적은 "어떤 파일 경로가 들어오든 실제로 있는지 확인해주는 것"이어야 합니다.


2. 추천하는 개선 방향 (일반화)
   특정 파일 이름(index.html)을 검사하지 말고, 들어온 경로 그대로 `getResource`를 찔러보고, 있으면 `true`, 없으면 `false`를 리턴하게 만드세요.


    1 public static boolean isExist(String filePath) {
    2     // 1. null이나 빈 문자열 방어
    3     if (filePath == null || filePath.isEmpty() || filePath.equals("/")) {
    4         return false;
    5     }
    6     
    7     // 2. 실제로 파일이 있는지 확인 (이름이 뭐든 상관없음!)
    8     URL url = ResponseUtils.class.getResource(filePath);
    9     return Objects.nonNull(url);
10 }


이렇게 하면:
* /index.html -> 존재하니까 true
* /favicon.ico -> 리소스 폴더에 없으니까 url이 null -> false
* /style.css -> 나중에 추가되면 알아서 true가 됨.


이렇게 수정하면 테스트도 통과하면서, 훨씬 유연하고 유지보수하기 좋은 코드가 됩니다!



> HttpJob.java 생각해 보기
'/index.html' 의 요청을 처리하고 응답합니다.
'/info.html' 요청이 추가된다면?
Executable interface를 구현한 /info.html 요청을 처리하는 InfoHttpJob을 구현하면 될까요?                                                     
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview

✦ 네, 아주 좋은 설계적 고민입니다!

만약 /index.html, /info.html 처럼 단순한 정적 파일이 아니라, 각 요청마다 서로 다른 로직이 필요하다면 어떻게 해야 할까요? (예: info.html은
DB에서 정보를 조회해서 보여줘야 함)


1. InfoHttpJob을 만드는 방법 (현재 구조에서의 확장)
   Executable 인터페이스를 구현해서 InfoHttpJob을 만들면 됩니다.


    1 public class InfoHttpJob implements Executable {
    2     // ... 생성자 ...
    3     
    4     @Override
    5     public void execute() {
    6         // DB 조회 로직...
    7         // Info 페이지 생성 로직...
    8         // 응답 전송...
    9     }
10 }

그리고 SimpleHttpServer에서 요청에 따라 HttpJob 대신 InfoHttpJob을 넣어줘야겠죠?


1 // SimpleHttpServer.java
2 if (path.equals("/info.html")) {
3     requestChannel.addHttpJob(new InfoHttpJob(client));
4 } else {
5     requestChannel.addHttpJob(new HttpJob(client));
6 }


단점: 요청 종류가 100개면 Job 클래스도 100개 생기고, 분기 처리(if-else)가 너무 복잡해집니다.

  ---


2. 더 나은 방법: Front Controller 패턴 (서블릿/스프링 방식)
   자바 웹 개발(Spring MVC)에서는 하나의 Job이 모든 요청을 다 받고(Front Controller), 내부적으로 적절한 처리기(Controller)를 찾아서 위임하는
   방식을 씁니다.


1. `HttpJob` (Front Controller): 모든 요청을 일단 다 받습니다.
2. `HandlerMapping` (지도): "이 요청은 누가 처리해야 해?"라고 물어봅니다.
    * /index.html -> StaticFileController
    * /info.html -> InfoController
3. `Controller` (실제 로직): 찾은 컨트롤러의 메서드를 실행합니다.


결론:
단순히 실습 단계라면 InfoHttpJob을 추가해보는 것도 좋은 경험입니다. 하지만 실제 프레임워크들은 "요청마다 Job을 따로 만드는 게 아니라, 하나의
Job 안에서 로직을 분기하는 구조"로 발전해왔다는 점을 기억해두시면 좋습니다.