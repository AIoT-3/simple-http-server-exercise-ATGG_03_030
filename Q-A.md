> HttpRequestImpl다시 읽어봐 일부만 먼저 구현했는데 어떤지 중간 점검해주고 parseBody에 만약 한글이 들어갔는데 깨지게 로그 출력되는데 이거     
개선방법 알려줘                                                                                                                             
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
╭─────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────╮
│ ✓  ReadFile src/.../HttpRequestImpl.java                                                                                                    │
│                                                                                                                                             │
╰─────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────╯
✦ HttpRequestImpl 구현 상태와 한글 깨짐 문제에 대한 점검 결과입니다.


1. initialize 루프의 치명적 오류 (Infinite Loop & Logic Error)


1 // 현재 코드 문제점
2 } else if (isEndLine(line)){ // 빈 줄(헤더 끝)을 만남
3     line = bufferedReader.readLine(); // 바디를 한 줄 읽음
4     if(isEndLine(line)) { break; }    // 또 빈 줄이면 끝냄
5     else {
6         parseBody(line); // 바디 파싱
7         // ★★★ 여기서 루프를 탈출(break)하지 않음! ★★★
8     }
9 }
* 문제: parseBody를 실행한 후 break를 안 하면, while(true) 루프가 계속 돌면서 isFirstLine이나 parseHeader를 또 시도하게 됩니다. 이미
  바디까지 다 읽었는데 말이죠.
* 해결: parseBody 호출 후에는 반드시 break;를 해서 initialize 메서드를 종료해야 합니다.


2. parseBody의 한계 (Content-Length 미사용)
* 문제: bufferedReader.readLine()으로 바디를 읽으면, 바디가 여러 줄로 되어 있거나 줄바꿈 문자가 없을 때 문제가 생길 수 있습니다. 특히
  바이너리 데이터나 긴 텍스트는 readLine으로 읽으면 안 됩니다.
* 정석: Content-Length 헤더 값을 먼저 읽고, 딱 그 길이만큼만 read(char[], ...)로 읽어야 합니다. (지금은 학습 단계라 readLine으로 넘어갈 수도
  있지만, 원칙은 그렇습니다.)


3. 한글 깨짐 문제 해결 (URL Decoding)
   로그에 %EB%A7%88%EB%A5%B4%EC%BD%94 처럼 외계어가 나오는 건 URL Encoding 때문입니다. 웹 브라우저는 한글을 안전하게 보내기 위해 퍼센트
   문자(%)로 변환해서 보냅니다.

이걸 다시 한글로 돌리려면 URLDecoder를 써야 합니다.


    1 import java.net.URLDecoder;
    2 import java.nio.charset.StandardCharsets;
    3
    4 private void parseBody(String line) {
    5     // ...
    6     for(String eachInfo : bodyInfo) {
    7         String[] keyValue = eachInfo.split("=");
    8         String key = keyValue[0].trim();
    9         // ★★★ 여기서 디코딩! ★★★
10         String value = URLDecoder.decode(keyValue[1].trim(), StandardCharsets.UTF_8);
11         
12         log.debug("key:{}, value={}", key, value); // 이제 한글 잘 나옴
13         queryMap.put(key, value);
14     }
15     // ...
16 }
* 주의: StandardCharsets.UTF_8을 쓰려면 import java.nio.charset.StandardCharsets;가 필요하고, 예외 처리가 필요할 수 있습니다.
  (UnsupportedEncodingException -> try-catch 또는 throw)


4. queryMap 덮어쓰기 문제
* 문제: parseBody에서 new HashMap<>()을 새로 만들어서 KEY_QUERY_PARAM_MAP에 덮어쓰고 있습니다.
* 상황: 만약 URL에도 파라미터가 있고(?id=1), Body에도 파라미터가 있다면(name=kim), Body 파싱하면서 URL 파라미터 정보가 다 날아갑니다.
* 해결: 기존에 있는 맵을 가져와서 추가(putAll or put)하거나, parseHttpRequestInfo에서도 headerMap에 넣기 전에 null 체크를 잘 해야 합니다.


수정 제안:


    1 // 기존 맵 가져오기 (없으면 새로 생성)
    2 Map<String, String> queryMap = (Map<String, String>) headerMap.get(KEY_QUERY_PARAM_MAP);
    3 if (queryMap == null) {
    4     queryMap = new HashMap<>();
    5 }
    6
    7 // ... 파싱 및 put ...
    8
    9 // 다시 저장
10 headerMap.put(KEY_QUERY_PARAM_MAP, queryMap);


> 내 방식대로 httprequestImpl의 parseBody 만들었어 다시 읽고 평가해줘                                                                         
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
╭─────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────╮
│ ✓  ReadFile src/.../HttpRequestImpl.java                                                                                                    │
│                                                                                                                                             │
╰─────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────╯
✦ HttpRequestImpl 코드를 전체적으로 검토한 결과, 이전의 피드백을 잘 반영하셨고 기능적으로도 상당히 완성도가 높습니다. 몇 가지 포인트에 대해
리뷰해 드리겠습니다.

1. 잘된 점 👍


* `parseBody` 로직 개선:
    * URLDecoder.decode(..., StandardCharsets.UTF_8)을 사용하여 한글 깨짐 문제를 완벽하게 해결했습니다.
    * 기존 KEY_QUERY_PARAM_MAP을 먼저 꺼내오고(get), 없으면 생성하는 방식으로 수정하여 URL 파라미터와의 덮어쓰기 문제를 해결했습니다.
    * trim() 처리를 꼼꼼하게 해서 공백 문제도 방지했습니다.
* `initialize` 루프 탈출:
    * parseBody(line) 호출 후에 break;를 추가하여 무한 루프 문제를 깔끔하게 해결했습니다.
* `getHeader("charset")` 구현:
    * Content-Type 헤더에서 charset 값을 추출하는 로직을 switch 문으로 깔끔하게 추가했습니다.


2. 아쉬운 점 & 주의사항 (개선 포인트)

* `getHeader("charset")`의 안전성:


1     String content = (String) headerMap.get("Content-Type");
2     int charsetIndex = content.indexOf("charset"); // 만약 content가 null이거나 charset이 없으면?
3     String charset = content.substring(charsetIndex); // 여기서 -1이면 에러 발생!
* Content-Type 헤더가 없거나, 있더라도 charset이라는 문자열이 없을 경우 StringIndexOutOfBoundsException이 발생할 위험이 있습니다.
* 방어 코드: if (content != null && content.contains("charset")) 같은 체크가 필요합니다.


* `isFirstLine`의 `Objects.isNull(line)` 체크:
    * if(Objects.isNull(line))에서 false를 리턴하면, initialize 루프의 else { parseHeader(line) }로 넘어가서 line.split(":")을 시도하다가
      NullPointerException이 날 수 있습니다.
    * 뭐, initialize에서 이미 readLine()이 null이면 break 하니까 실제로는 일어날 일이 없겠지만, 메서드 자체만 보면 조금 위험해 보입니다.


* `KEY_HTTP_METHOD` 등의 혼용:
    * 여전히 headerMap에 HTTP-METHOD 같은 내부 키를 섞어서 쓰고 계십니다. (이전에 멤버 변수로 분리하는 게 좋다고 말씀드렸던 부분)
    * 하지만 지금 당장 기능 구현이 우선이라면, 현재 로직상으로는 충돌만 안 나면 돌아가는 데 문제는 없습니다.


3. 총평
   현재 상태로 POST 요청 처리와 한글 데이터 파싱 기능은 정상 동작할 것입니다. 테스트(HttpRequestImplTest)를 돌려보시면 대부분 통과할 것으로
   보입니다. 아주 잘 만드셨습니다!


특히 parseBody 부분의 디코딩 처리는 아주 훌륭합니다.

> 했어 그다음 어떻게해                                                                                                                        
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 좋습니다! doPost까지 구현하셨으면, 이제 실제 테스트와 확인을 해볼 차례입니다.


1. SimpleHttpServer 등록 확인
   아까 말씀드린 대로 SimpleHttpServer.java의 main이나 생성자 부분에서 RegisterHttpService를 /register.html 경로에 등록했는지 다시 한번
   확인해주세요.


1 // SimpleHttpServer.java
2 context.setAttribute("/register.html", new RegisterHttpService()); // 이 줄 필수!

2. 서버 실행 및 접속 테스트
   이제 서버(App.main())를 실행하고, 웹 브라우저를 켭니다.


1. 접속: 주소창에 http://localhost:8080/register.html 입력.
2. 화면: 회원가입 폼이 나오는지 확인. (아이디, 비번, 이메일 입력칸)
3. 입력:
    * 아이디: marco (한글 테스트: 마르코)
    * 비번: 1234
    * 이메일: test@test.com
4. 전송: "회원가입" 버튼 클릭!
5. 결과 확인:
    * 성공 시: 화면이 깜빡이면서 /index.html?userId=marco (또는 %EB%...) 주소로 이동해야 합니다.
    * 인덱스 페이지: "환영합니다, marco님!" 같은 메시지가 보이면 완벽 성공입니다. (인덱스 페이지에서 userId 파라미터를 읽어서 보여주는
      로직이 있다면)


3. 디버깅 (만약 안 되면?)
* 404 에러: SimpleHttpServer에 등록 안 된 것임.
* 405 에러: doPost가 호출되지 않고 Method Not Allowed가 뜬 것임. (HttpRequestImpl의 메서드 파싱 문제일 수 있음)
* 한글 깨짐: HttpRequestImpl.parseBody의 디코딩 로직 다시 점검.
* 반응 없음: doPost에서 writer.flush()나 close()를 안 했거나, 헤더 끝에 빈 줄(\r\n\r\n)을 안 넣었을 수 있음.


이제 직접 눈으로 확인해보세요! 잘 될 겁니다.

✦ 분석 결과, 현재 서버가 멈춘 것처럼 보이는 현상(Hang)의 원인은 `HttpRequestImpl`의 파싱 로직 버그로 인한 스레드 블로킹(Thread Blocking)입니다.


🛑 원인: 없는 바디를 기다리는 중
로그가 line: (빈 줄)에서 멈춘 이유는 GET 요청이라 바디가 없는데, 서버는 바디를 읽으려고 대기하고 있기 때문입니다.


현재 코드 (`HttpRequestImpl.java`):


1 } else if (isEndLine(line)) { // 빈 줄(헤더 끝) 만남
2     line = bufferedReader.readLine(); // ★ 여기서 문제 발생! ★
3     // GET 요청은 바디가 없어서 여기서 다음 줄을 기다리며 무한 대기 상태가 됨
4     // 클라이언트는 다 보냈다고 생각하고 응답 기다림 -> 서버는 더 내놔라 기다림 -> 무한 대치
5     
6     if(isEndLine(line)) { break; }
7     else { parseBody(line); }
8 }


🛠️ 해결책: Content-Length 확인 필수
무턱대고 readLine()을 하면 안 됩니다. "바디가 있는 경우에만" 읽어야 합니다.


1. 헤더 파싱 중: Content-Length 값을 찾아서 저장해둡니다.
2. 빈 줄 만남:
    * Content-Length가 0보다 크면 -> 바디 읽기 시도 (parseBody)
    * Content-Length가 없거나 0이면 -> 즉시 종료 (`break`)

수정 코드 제안:


    1 private int contentLength = 0; // 멤버 변수 추가
    2
    3 // ... initialize 메서드 내부 ...
    4 } else if (isEndLine(line)) {
    5     // 헤더 다 읽음! 바디가 있는지 확인
    6     if (this.contentLength > 0) {
    7         // 바디가 있을 때만 읽기 시도
    8         char[] bodyChars = new char[contentLength];
    9         bufferedReader.read(bodyChars, 0, contentLength);
10         parseBody(new String(bodyChars));
11     }
12     break; // 파싱 끝!
13 } else {
14     parseHeader(line); // 헤더 읽으면서 Content-Length 있으면 저장해두기
15 }


parseHeader 메서드에서 Content-Length가 나오면 숫자로 변환해서 this.contentLength에 저장해두는 로직을 추가해야 합니다. 그래야 GET 요청(바디
없음)일 때 readLine()을 호출하지 않고 바로 넘어가서 정상 동작하게 됩니다.

> 이 흐름을 각 클래스의 코드 흐름으로 설명해줘                                                                                                
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 네, "회원가입 버튼 클릭 -> 리다이렉션 -> 메인 페이지"까지의 과정을 각 클래스별 코드 흐름으로 아주 상세하게 짚어드리겠습니다.

  ---


1단계: 폼 전송 (POST 요청)
사용자가 브라우저에서 회원가입 버튼을 클릭합니다.
브라우저는 다음과 같은 HTTP 요청을 서버로 보냅니다.


1 POST /register.html HTTP/1.1
2 Host: localhost:8080
3 Content-Type: application/x-www-form-urlencoded
4 Content-Length: 35
5
6 userId=marco&userPassword=1234&...


2단계: 요청 접수 및 파싱 (HttpRequestImpl)
1. `SimpleHttpServer`: serverSocket.accept()로 연결을 받고, HttpJob을 생성합니다.
2. `HttpRequestImpl`:
    * initialize()가 실행됩니다.
    * 첫 줄(POST /register.html ...)을 읽고 method="POST", uri="/register.html"로 파싱합니다.
    * 헤더(Content-Length: 35 등)를 읽습니다.
    * 빈 줄(\r\n)을 만나면, Content-Length만큼 바디(userId=marco...)를 읽어서 parameterMap에 저장합니다. (이때 URLDecoder 사용)


3단계: 서비스 실행 (RegisterService.doPost)
1. `HttpJob`: execute() 메서드에서 uri가 /register.html이므로 RegisterService를 선택합니다.
2. `RegisterService`:
    * method가 POST이므로 service() -> doPost()가 호출됩니다.
    * httpRequest.getParameter("userId")를 호출해서 "marco" 값을 꺼냅니다.
    * (여기서 원래는 DB 저장 로직이 있겠지만 생략)
    * 응답 준비 (리다이렉션):
        * responseHeader를 만듭니다.
        * 상태 코드: `302` (Found)
        * 헤더 추가: Location: /index.html?userId=marco
        * httpResponse.getWriter().write(...)로 이 헤더를 전송합니다.


4단계: 브라우저의 이동 (자동 GET 요청)
브라우저는 302 응답을 받고, Location 헤더에 적힌 주소로 즉시 새로운 요청을 보냅니다.
1 GET /index.html?userId=marco HTTP/1.1
2 Host: localhost:8080
3 ...


5단계: 메인 페이지 요청 (IndexHttpService.doGet)
1. `SimpleHttpServer`: 새 연결을 받습니다. (이전 연결은 끊겼을 수 있음)
2. `HttpRequestImpl`:
    * 이번엔 GET /index.html?userId=marco ...를 파싱합니다.
    * method="GET", uri="/index.html", parameterMap엔 userId="marco"가 들어갑니다.
3. `HttpJob`: uri가 /index.html이므로 IndexHttpService를 선택합니다.
4. `IndexHttpService`:
    * doGet()이 실행됩니다.
    * /index.html 파일을 읽어옵니다. (<html>...${userId}...</html>)
    * httpRequest.getParameter("userId")로 "marco"를 꺼내서, HTML 안의 ${userId}를 "marco"로 치환합니다. (replace)
    * 완성된 HTML을 httpResponse로 전송합니다.


6단계: 화면 출력
브라우저는 최종적으로 받은 HTML(IndexHttpService가 보낸 것)을 화면에 그립니다.
사용자는 "가입 버튼 눌렀더니 메인 페이지로 왔네? 내 아이디(marco)도 떠있네!"라고 느끼게 됩니다.


핵심:
* RegisterService는 화면(HTML)을 주는 게 아니라 "이동 명령(302 + Location)"만 줍니다.
* 실제 화면은 브라우저가 이동한 후 IndexHttpService가 줍니다.

▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀
> 처음에 post요청을 보내는데 register.html파일 안에서 설명해줘 <form method="post" action="./register.html"                                   
enctype="application/x-www-form-urlencoded" > 이거인데 현재 회원가입 박스는 이거잖아 <button type="submit">회원가입</button> 얼핏보면 두개  
사이의 연관성이 없는데 어떻게해서 이게 그렇게 post요청을 박스를 누르면 되는거야?                                                            
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 아, HTML 폼(Form)의 작동 원리가 궁금하셨군요! `<form>` 태그와 `<button>` 태그 사이의 보이지 않는 끈끈한 관계를 설명해 드릴게요.

핵심: 버튼은 폼 안에 살고 있다 (부모-자식 관계)


    1 <!-- 1. 부모 (대장) -->
    2 <form method="post" action="./register.html" ...>
    3     
    4     <!-- 2. 자식들 (입력창) -->
    5     <input type="text" name="userId" ...>
    6     <input type="password" ...>
    7
    8     <!-- 3. 자식 (행동대장) -->
    9     <button type="submit">회원가입</button>
10
11 </form> <!-- 폼 끝 -->


1. 영역 (Scope)
   button 태그가 <form> 태그의 시작(`<form>`)과 끝(`</form>`) 사이에 위치하고 있죠?
   이것만으로도 버튼은 "나는 이 폼의 소속이야!"라고 선언한 것입니다.


2. 타입 (Type="submit")
   버튼의 type="submit" 속성이 결정적입니다.
   이 속성은 브라우저에게 이렇게 말합니다.
> "나(버튼)를 누르면, 내가 소속된 폼(부모)한테 가서 '야! 주인님이 제출하랜다! 설정된 대로 발사해!'라고 일러바쳐."


3. 연쇄 작용 (Trigger)
1. 사용자가 [회원가입] 버튼을 클릭합니다.
2. 버튼(submit)은 자기를 감싸고 있는 가장 가까운 <form> 태그를 찾습니다.
3. 찾은 폼의 설정(method="post", action="./register.html")을 읽습니다.
4. 폼 안에 있는 모든 입력값(input)들을 묶어서, 설정된 주소로 POST 요청을 날려버립니다.


요약
두 태그가 멀리 떨어져 있는 것처럼 보여도, HTML 구조상 `<form> ... </form>` 안에 `<button>`이 들어있다면 그 버튼은 "폼 제출 버튼"이 됩니다.
(별도로 type="button"이라고 지정하지 않는 한, 기본값도 submit입니다.)


그래서 버튼을 누르는 순간, 부모인 폼이 작동해서 POST 요청을 보내게 되는 것입니다.

> 처음에 접속할때 responseHeader와 responseBody를 write하면 클라이언트에게 보여지기까지 어떤 코드흐름타더라? (doGET -> 클라이언트 흐름)                                 
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ 서버에서 writer.write(header)와 writer.write(body)를 했을 때, 클라이언트(브라우저) 화면에 짠! 하고 나타나기까지의 코드 및 네트워크 흐름을
정리해 드립니다.


1. 서버 내부 흐름 (Java)
1. 쓰기 (`write`):
    * IndexHttpService가 PrintWriter에 문자열(HTML)을 씁니다.
    * 이 데이터는 일단 메모리 버퍼(Buffer)에 차곡차곡 쌓입니다. (바로 날아가는 게 아님!)
2. 전송 (`flush` / `close`):
    * writer.flush()를 호출하거나 try-with-resources가 끝나서 close()가 호출되면, 버퍼에 있던 데이터가 솨아악 쏟아집니다.
    * 이 데이터는 Socket.getOutputStream()을 타고 운영체제(OS)의 네트워크 스택(TCP/IP 계층)으로 넘어갑니다.


2. 네트워크 여행 (TCP/IP)
1. 패킷 분할: OS는 거대한 HTML 덩어리를 잘게 쪼개서 패킷(Packet)으로 만듭니다.
2. 전송: 인터넷 선을 타고 슝슝 날아가서 사용자 컴퓨터에 도착합니다.


3. 클라이언트 내부 흐름 (Browser)
1. 수신: 브라우저가 소켓을 통해 패킷들을 받아서 다시 하나로 조립합니다.
2. 파싱 (Parsing):
    * 먼저 헤더를 읽습니다. "아, 200 OK네. text/html이네. HTML 파서 준비!"
    * 그다음 바디(Body)를 읽습니다. (<html>...</html>)
3. 렌더링 (Rendering):
    * 브라우저 엔진(Chrome의 Blink 등)이 HTML 태그를 해석합니다.
    * <h1>은 크게, <table>은 표로, <input>은 입력창으로 그립니다.
4. 완료: 사용자의 모니터에 우리가 만든 웹 페이지가 보입니다!


요약
코드(`write`) -> 메모리 버퍼 -> 소켓 스트림 -> 랜선(TCP/IP) -> 브라우저 수신 -> 해석(Parsing) -> 그림 그리기(Rendering)


이 모든 과정이 눈 깜짝할 새(밀리초 단위)에 일어납니다.