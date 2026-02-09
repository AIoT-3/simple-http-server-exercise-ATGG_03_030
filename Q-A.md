> 이 코드가 지금 클라이언트가 서버의 소켓에 연결한다음 request에서 서버에서 받은걸 requestBuilder로 처리를 하는데 왜 request로 명명했는지 이유
> 
✦ `requestBuilder`라고 이름을 지은 이유는 HTTP 프로토콜의 통신 구조 때문입니다.

서버 관점에서 데이터의 흐름을 보면 다음과 같습니다:


1. 요청 (Request): 클라이언트(브라우저) → 서버
    * 클라이언트가 서버에게 "이 페이지를 주세요"라고 데이터를 보냅니다.
    * 이것이 HTTP Request입니다.
    * 코드에서 bufferedReader.readLine()으로 읽어들이는 데이터가 바로 이 요청(Request) 내용입니다.
    * 따라서 이 데이터를 쌓아두는(Build) 변수명을 requestBuilder라고 지은 것입니다.


2. 응답 (Response): 서버 → 클라이언트(브라우저)
    * 서버가 요청을 처리하고 "여기 있습니다" 하고 데이터를 보냅니다.
    * 이것이 HTTP Response입니다.
    * 코드 아래쪽에 보면 responseHeader, responseBody라는 변수명이 등장하는 이유입니다.


요약하자면:
서버가 받는(Read) 데이터는 요청(Request)이고,
서버가 보내는(Write) 데이터는 응답(Response)이기 때문입니다.



> todo13에서 responseBody에 length 반환할떄 toString을 먼저 하는이유                                                                                                  

✦ responseBody는 문자열을 조립 중인 `StringBuilder` 객체이지, 아직 완성된 문자열 그 자체가 아니기 때문입니다.

1. 길이를 재려면 '완성된 문자열'이 필요: StringBuilder 안에 내용이 담겨 있긴 하지만, 정확한 바이트(byte) 길이를 구하려면 먼저 toString()으로 하나의 String으로
   만들어야 합니다.
2. 한글 처리 (UTF-8): 단순히 글자 수(length())가 아니라 바이트 수가 중요합니다. 영어는 1글자가 1바이트지만, 한글은 1글자가 3바이트입니다. 그래서
   responseBody.toString().getBytes("UTF-8").length 처럼 변환 과정을 거쳐야 정확한 전송 크기를 알 수 있습니다.

따라서 코드는 보통 이런 흐름이 됩니다:


1 // 1. StringBuilder를 문자열로 변환하고
2 String bodyContent = responseBody.toString();
3
4 // 2. 해당 문자열의 바이트 길이를 구해서 헤더에 넣음
5 int contentLength = bodyContent.getBytes("UTF-8").length;
6 responseHeader.append(String.format("Content-Length: %d%s", contentLength, CRLF));

> 그럼 이제 실제 구동시 append한 코드들의 실제 표시 시나리오를 해줘                                                                                                   

✦ 네, start() 메서드 내에서 작성한 코드들이 실행되었을 때, 실제로 어떤 데이터가 만들어지고 클라이언트(브라우저)로 전송되는지 시나리오를 보여드리겠습니다.


가정
* 클라이언트(브라우저)가 서버에 접속 요청을 보냄.
* 서버는 responseBody에 <html><body><h1>hello java</h1></body></html>를 담았다고 가정.
* 한글이 없으므로 글자 수 = 바이트 수 (총 46바이트).

  ---

1. StringBuilder에 데이터 쌓기 (내부 동작)


코드가 실행되면서 responseHeader와 responseBody 빌더에 차곡차곡 문자열이 쌓입니다.

`responseBody` 상태:
1 <html><body><h1>hello java</h1></body></html>


`responseHeader` 상태 (순서대로 append):
1. HTTP/1.0 200 OK\r\n (상태 줄)
2. Server: HTTP server/0.1\r\n (서버 정보)
3. Content-type: text/html; charset=UTF-8\r\n (문서 타입)
4. Connection: close\r\n (연결 종료 알림)
5. Content-Length: 46\r\n (본문 길이)
6. \r\n (헤더와 본문을 구분하는 빈 줄 - 매우 중요)

  ---

2. 소켓을 통해 전송되는 실제 데이터 스트림 (Wire)


bufferedWriter.write()와 flush()가 호출되면, 클라이언트는 아래와 같은 텍스트 덩어리를 받게 됩니다.


1 HTTP/1.0 200 OK
2 Server: HTTP server/0.1
3 Content-type: text/html; charset=UTF-8
4 Connection: close
5 Content-Length: 46
6
7 <html><body><h1>hello java</h1></body></html>
(위의 빈 줄이 헤더와 바디의 경계입니다)

  ---

3. 클라이언트(브라우저)의 처리


1. 헤더 파싱: 브라우저는 첫 줄을 보고 "아, 성공했구나(200 OK)"라고 이해합니다.
2. 콘텐츠 확인: Content-type을 보고 "이건 HTML 문서니까 화면에 그려야겠네"라고 판단합니다.
3. 길이 확인: Content-Length: 46을 보고 "46바이트만큼 읽으면 끝이구나"라고 알게 됩니다.
4. 렌더링: 빈 줄 아래의 <html>...</html> 내용을 읽어서 화면에 hello java 라는 큰 제목을 표시합니다.
5. 연결 종료: Connection: close를 확인하고 서버와의 연결을 끊습니다.


이것이 우리가 작성한 코드가 실제로 동작하는 시나리오입니다.
---------------------------------------------------------------------------------------------

<코드>

> simpleHtttpServerTest코드의 request1 매서드 설명
1. 테스트 준비 (Setup)

    1 @Test
    2 @DisplayName("status code : 200 ok")
    3 void request1() throws ... {
    4     // HttpClient: 브라우저처럼 요청을 보낼 수 있는 클라이언트 객체 생성
    5     HttpClient httpClient = HttpClient.newHttpClient();
    6     
    7     // HttpRequest: "http://localhost:9999로 요청을 보내겠다"는 주문서 작성
    8     HttpRequest request = HttpRequest.newBuilder()
    9             .uri(new URI(String.format("http://localhost:%d",TEST_PORT))) // 주소 설정
   10             .build();

2. 요청 전송 및 응답 수신 (Execution)



1     // 클라이언트가 서버에 주문서(request)를 보내고, 결과(response)를 받아옴
2     // BodyHandlers.ofString(): 응답 본문(Body)을 문자열(String)로 받겠다고 지정
3     HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
4     
5     // 디버깅용 로그: 실제로 뭐가 왔는지 콘솔에 찍어봄
6     log.debug("response:{}", response.body());


3. 검증 (Verification) - TODO#100
   이 부분이 작성해야 할 핵심입니다.
   서버가 보낸 응답의 상태 코드(Status Code)가 200인지 확인해야 합니다.


1     // TODO#100 - response.statusCode() == 200 검증 합니다.
2     // 예: Assertions.assertEquals(200, response.statusCode());
* response.statusCode(): 서버가 보내준 숫자 코드 (성공하면 200)
* Assertions.assertEquals(기대값, 실제값): 두 값이 다르면 테스트를 실패시킴.


요약: "내가 만든 서버에 접속했을 때, 서버가 'OK(200)'라고 정상적으로 대답하는가?"를 확인하는 테스트입니다.

> 내가 직접 수정했고 그럼 .body()를 하지않은 <String> response의 원형은 뭐야?                                                                     

✦ HttpResponse<String> response 객체 자체(response)의 원형(타입)은 Java 표준 라이브러리인 `java.net.http.HttpResponse` 인터페이스의 구현체입니다.


이 객체는 단순히 본문(body) 내용만 담고 있는 것이 아니라, HTTP 응답에 대한 모든 메타데이터를 포함하고 있는 "종합 선물 세트" 같은 객체입니다.


response 객체가 가지고 있는 주요 정보들은 다음과 같습니다:


1. Status Code: response.statusCode() (예: 200, 404)
2. Headers: response.headers() (Content-Type, Server 정보 등)
3. Body: response.body() (실제 HTML 내용 등)
4. Request 정보: response.request() (이 응답을 받게 된 원인인 요청 정보)
5. URI: response.uri() (요청했던 주소)
6. Version: response.version() (HTTP/1.1, HTTP/2 등)


그래서 response.toString()을 호출하면, 보통 "이것은 HttpResponse 객체이고 상태 코드는 200입니다..." 같은 요약 정보가 나오지, 실제 HTML 본문
전체가 나오지는 않습니다. (구현체마다 다르지만 일반적으로 디버깅용 요약 정보입니다.)


비유하자면:
* `response`: 택배 상자 그 자체 (송장, 박스, 포장 상태 포함)
* `response.body()`: 택배 상자 안에 들어있는 실제 물건(HTML)


그래서 내용물을 확인하려면 반드시 상자를 열어서 물건을 꺼내는 .body()를 호출해야 합니다.

> HttpResponse<T>안의 T 내용이 바뀌는기준                                                                                                         
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄
Responding with gemini-3-pro-preview
✦ HttpResponse<T>에서 <T> (제네릭 타입)가 결정되는 기준은 `HttpClient.send()` 메서드를 호출할 때 두 번째 파라미터로 넘겨주는 `BodyHandler`에 달려
있습니다.


즉, "서버에서 온 데이터를 내가 어떤 형태로 받고 싶은가?" 를 개발자가 정하는 것입니다.

예시로 보는 타입 변화

1. 문자열로 받고 싶을 때 (`HttpResponse<String>`)


1     // BodyHandlers.ofString()을 사용하면 T는 String이 됩니다.
2     HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
3     String body = response.body(); // HTML 텍스트 등이 들어옴

2. 바이트 배열로 받고 싶을 때 (`HttpResponse<byte[]>`)
   * 이미지나 파일 다운로드 등에 사용합니다.


1     // BodyHandlers.ofByteArray()를 사용하면 T는 byte[]가 됩니다.
2     HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
3     byte[] imageBytes = response.body();


3. 파일로 바로 저장하고 싶을 때 (`HttpResponse<Path>`)
   * 큰 파일을 받을 때 메모리를 아끼기 위해 사용합니다.


1     // BodyHandlers.ofFile(...)을 사용하면 T는 Path(파일 경로)가 됩니다.
2     HttpResponse<Path> response = client.send(request, HttpResponse.BodyHandlers.ofFile(Paths.get("download.jpg")));
3     Path filePath = response.body(); // 저장된 파일의 경로


4. 그냥 무시하고 싶을 때 (`HttpResponse<Void>`)
   * 데이터는 필요 없고 상태 코드만 확인할 때 씁니다.
     1     HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
     2     // response.body()는 null 반환


결론:
T의 타입은 서버가 주는 데이터에 따라 자동으로 바뀌는 것이 아니라, 개발자가 `send()` 메서드의 두 번째 인자(`BodyHandler`)를 무엇으로 지정하느냐에
따라 결정됩니다.

> Content-Type을 firstValue하면 나오는 내용물은?
✦ response.headers().firstValue("Content-Type")을 호출했을 때 나오는 내용물은 서버가 보낸 헤더 문자열 그대로인 `text/html; charset=UTF-8` 입니다.

(물론 SimpleHttpServer.java에서 그렇게 보내도록 구현했다는 가정하에요.)


상세 과정

1. 서버 코드 (`SimpleHttpServer.java`):


1     // 이렇게 문자열을 조합해서 보냅니다.
2     responseHeader.append("Content-type: text/html; charset=UTF-8\r\n");


2. 클라이언트 수신 (`SimpleHttpServerTest.java`):
    * firstValue("Content-Type")은 Content-Type: 뒤에 있는 값 전체를 문자열로 가져옵니다.

3. 반환되는 값 (String):


1     "text/html; charset=UTF-8"


주의할 점
이 값은 하나의 긴 문자열입니다.
만약 여기서 "text/html"만 뽑고 싶거나 "UTF-8"만 확인하고 싶다면, 받은 문자열을 다시 쪼개는(파싱) 과정이 필요합니다.


테스트 코드(request3, request4)에서는 이 문자열을 가져와서 검증하게 됩니다.

> 그러면 각각 서버랑 메인 스레드가 따로논다고 햇는데 이 테스트코드를 실행했을때 각 스레드의 생성과 진행 시나리오및 동작 타이밍 시나리오를 알려줘  
▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄

✦ 테스트 코드를 실행했을 때 메인 스레드(JUnit 테스트)와 서버 스레드(SimpleHttpServer)가 어떻게 생성되고 상호작용하는지 시나리오를 그려드리겠습니다.


등장인물
1. 메인 스레드 (Main Thread): JUnit 테스트를 실행하고, 클라이언트 역할(HttpClient)을 합니다.
2. 서버 스레드 (Server Thread): SimpleHttpServer를 돌리며 accept()로 대기하는 역할입니다.

  ---

시간순 시나리오


1. 시작 단계 (@BeforeAll)
1. [메인 스레드]: 테스트 클래스 실행 시작. beforeAllSetUp() 메서드 호출.
2. [메인 스레드]: new Thread(...)로 서버 스레드 생성 및 .start() 호출.
3. [메인 스레드]: 서버 스레드가 뜨기를 기다리지 않고(비동기), 바로 다음 단계로 넘어갈 준비를 함.
    * (여기서 아주 약간의 타이밍 이슈가 있을 수 있습니다. 서버가 뜨기 전에 테스트가 먼저 실행되면 연결 거부 에러가 날 수 있지만, 보통 서버 소켓
      생성은 매우 빠릅니다.)
4. [서버 스레드]: SimpleHttpServer 생성자 실행 (ServerSocket 바인딩). 포트 9999번 점유.
5. [서버 스레드]: start() 메서드 진입 → while(true) → serverSocket.accept()에서 블로킹(멈춤) 상태로 대기. (클라이언트가 올 때까지 잠듦)


2. 테스트 실행 단계 (@Test - request1, request2 ...)
   (각 테스트 메서드마다 반복)


6. [메인 스레드]: request1() 시작. HttpClient 생성.
7. [메인 스레드]: http://localhost:9999로 연결 요청(send).
8. [서버 스레드]: accept()에서 깨어남! 클라이언트 연결을 감지하고 Socket을 생성.
9. [서버 스레드]: while 루프를 돌며 bufferedReader.readLine()으로 요청 메시지를 읽음.
10. [메인 스레드]: 요청 데이터를 다 보내고 응답이 올 때까지 대기(Blocking).
11. [서버 스레드]: 요청을 다 읽고, requestBuilder에 저장하고, 로그 찍고, 응답(HTTP 200 OK...)을 생성하여 전송(write, flush).
12. [서버 스레드]: try-with-resources 블록이 끝나면서 클라이언트 소켓(Socket)을 닫음. 다시 while(true) 처음으로 돌아가 accept() 대기 모드로
    진입.
13. [메인 스레드]: 서버의 응답을 받음. HttpResponse 객체 생성.
14. [메인 스레드]: Assertions로 값 검증. 테스트 통과/실패 판정.


3. 종료 단계 (@AfterAll)
15. [메인 스레드]: 모든 테스트 메서드 종료 후 tearDown() 호출.
16. [메인 스레드]: Thread.sleep(1000) 실행. 1초 동안 멈춤.
    * 이 시간 동안 혹시 서버 스레드가 마지막 로그를 찍거나 정리할 작업이 있다면 수행함.
17. [메인 스레드]: 1초 후 깨어남. 테스트 프로세스 전체 종료.
18. [서버 스레드]: 메인 프로세스가 죽으면서 강제로 함께 종료됨 (JVM 종료).

  ---


핵심 포인트
* 병렬 실행: 서버는 계속 while 루프를 돌며 살아서 기다리고, 테스트(메인 스레드)는 필요할 때마다 접속해서 일을 시킵니다.
* 동기화: send()와 accept() 사이에서 네트워크를 통해 자연스럽게 순서가 맞춰집니다(Synchronized).
* 수명 주기: 서버 스레드는 while(true)라서 스스로 죽지 않습니다. 메인 스레드(테스트)가 끝나서 JVM이 내려가야만 비로소 죽습니다.


> 웹페이지에서 http://localhost:8080을 조회할때마다 로그에 계속 새롭게 찍히는 동작원리 설명

✦ 웹페이지에서 새로고침을 할 때마다 로그가 좍 찍히는 현상은 `SimpleHttpServer`의 `while(true)` 루프 구조 때문입니다.

전체 동작 원리 (Step-by-Step)


1. 서버 대기 중 (Listening)
    * 서버는 start() 메서드 안의 while(true) 루프 안에서 client = serverSocket.accept();를 만나 멈춰 있습니다.
    * "누가 올 때까지 기다리자..." 하고 잠들어 있는 상태입니다.


2. 브라우저 접속 (Request)
    * 사용자가 주소창에 localhost:8080을 치거나 새로고침을 합니다.
    * 브라우저가 서버 포트(8080)를 노크합니다.


3. 서버 깨어남 & 연결 수락
    * accept()가 풀리면서 클라이언트와 연결된 Socket이 하나 만들어집니다.
    * 이제 코드가 아래로 쭉 실행되기 시작합니다.


4. 요청 읽기 (Logging Request)
    * 내부 while 문을 돌면서 브라우저가 보낸 메시지(GET, Host, User-Agent 등)를 한 줄씩 읽습니다.
    * 읽을 때마다 log.debug("{}", line);이 실행되면서 로그창에 브라우저의 정보들이 줄줄이 찍힙니다.
    * 빈 줄("")을 만나면 "아, 요청 다 읽었다" 하고 읽기를 멈춥니다.


5. 응답 작성 및 전송 (Sending Response)
    * responseHeader와 responseBody를 열심히 조립합니다.
    * log.debug("header:{}...", ...)와 log.debug("body:{}...", ...)를 실행하여 내가 뭘 보냈는지 로그에 남깁니다.
    * 클라이언트에게 데이터를 쏩니다(flush).


6. 연결 종료 및 재시작 (Loop Back)
    * try-with-resources 블록이 끝나면서 이번 요청에 대한 소켓(client)은 닫힙니다.
    * 코드는 다시 while(true)의 맨 위로 올라갑니다.
    * 다시 accept()를 만나서 1번 상태(대기)로 돌아갑니다.


결론
로그가 계속 새로 찍히는 이유는 서버가 한 번 응답해주고 죽는 게 아니라, 무한 루프를 돌면서 다음 손님(요청)을 계속 받아서 처리해주기 때문입니다.
새로고침 할 때마다 이 과정이 처음부터 끝까지 한 번씩 실행되는 것입니다.