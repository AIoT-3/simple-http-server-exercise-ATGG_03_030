# HTTP 기초 배경지식

이 문서는 `simple-http-server-exercise` 프로젝트를 이해하고 구현하기 위해 필요한 HTTP 및 네트워크 프로그래밍의 기초 내용을 정리한 것입니다.

## 1. HTTP 프로토콜의 기본 구조
HTTP(HyperText Transfer Protocol)는 클라이언트(브라우저 등)와 서버 간에 데이터를 주고받는 규칙입니다.
*   **요청(Request)과 응답(Response)**: 클라이언트가 요청을 보내면 서버가 응답을 보내는 구조입니다.
*   **비연결성(Connectionless)**: 기본적으로 한 번의 요청과 응답을 마치면 연결을 끊습니다. (HTTP/1.1의 Keep-Alive 제외 시)
*   **무상태(Stateless)**: 서버가 클라이언트의 이전 상태를 기억하지 않습니다.

## 2. HTTP 메시지 구조 (텍스트 기반)
HTTP 메시지는 사람이 읽을 수 있는 텍스트로 구성되며, **CRLF (`
`)** 로 줄 바꿈을 구분합니다.

### 요청(Request) 메시지 예시
```http
GET /index.html HTTP/1.1   <-- Start Line (Method, Path, Protocol Version)
Host: localhost:8080       <-- Headers (Key: Value)
User-Agent: Mozilla/5.0
                           <-- Empty Line (헤더와 바디 구분, 필수)
(Body content...)          <-- Body (POST 등의 메서드에서 사용)
```

### 응답(Response) 메시지 예시
```http
HTTP/1.1 200 OK            <-- Status Line (Protocol Version, Status Code, Reason Phrase)
Content-Type: text/html    <-- Headers
Content-Length: 123
                           <-- Empty Line (필수)
<html>...</html>           <-- Body (실제 데이터)
```

## 3. 주요 HTTP 헤더 (Headers)
프로젝트 내 TODO 항목에서 다루는 핵심 헤더들입니다.
*   **Content-Type**: 응답 본문(Body)의 데이터 종류를 설명합니다. (예: `text/html; charset=UTF-8`)
*   **Content-Length**: 응답 본문의 길이(바이트 단위)를 명시합니다. TCP 통신에서 데이터를 어디까지 읽어야 할지 알려줍니다.
*   **Connection**: 연결 관리 방식입니다. `Connection: close`는 응답 후 연결을 즉시 종료하겠다는 의미입니다.
*   **Server**: 서버 소프트웨어의 정보를 나타냅니다.

## 4. HTTP 상태 코드 (Status Code)
*   **200 OK**: 요청이 성공적으로 처리됨.
*   **404 Not Found**: 요청한 리소스를 찾을 수 없음.
*   **500 Internal Server Error**: 서버 내부 오류.

## 5. 자바 네트워크 프로그래밍 기초 (Socket)
이 프로젝트는 저수준 소켓을 사용하여 HTTP 서버를 직접 구현합니다.
*   **ServerSocket**: 서버에서 특정 포트(예: 8080)를 열고 클라이언트의 연결을 기다리는(Listening) 역할.
*   **Socket**: 클라이언트와 실제로 데이터(I/O 스트림)를 주고받는 통로.
*   **Input/Output Stream**: 소켓을 통해 들어오는 요청을 읽고(`BufferedReader`), 응답을 쓰는(`BufferedWriter`) 스트림 처리.
