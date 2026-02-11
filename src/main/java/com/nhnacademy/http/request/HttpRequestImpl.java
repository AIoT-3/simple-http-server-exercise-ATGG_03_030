/*
 * +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 * + Copyright 2024. NHN Academy Corp. All rights reserved.
 * + * While every precaution has been taken in the preparation of this resource,  assumes no
 * + responsibility for errors or omissions, or for damages resulting from the use of the information
 * + contained herein
 * + No part of this resource may be reproduced, stored in a retrieval system, or transmitted, in any
 * + form or by any means, electronic, mechanical, photocopying, recording, or otherwise, without the
 * + prior written permission.
 * +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 */

package com.nhnacademy.http.request;

import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.net.Socket;
import java.util.*;

@Slf4j
public class HttpRequestImpl implements HttpRequest {
    /* TODO#2 HttpRequest를 구현 합니다.
     *  test/java/com/nhnacademy/http/request/HttpRequestImplTest TestCode를 실행하고 검증 합니다.
     */
    private final Socket client;

    private String method;
    private String requestURI;
    private final Map<String, String> parameterMap = new HashMap<>();
    private final Map<String, String> headerMap = new HashMap<>();
    private final Map<String, Object> attributeMap = new HashMap<>();

    private final static String KEY_HTTP_METHOD = "HTTP-METHOD";
    private final static String KEY_QUERY_PARAM_MAP = "HTTP-QUERY-PARAM-MAP";
    private final static String KEY_REQUEST_URI="HTTP-REQUEST-URI";
    private final static String HEADER_DELIMER=":";

    public HttpRequestImpl(Socket client) {
        this.client = client;
        initialize();
    }

    private void initialize() {

        try {
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(client.getInputStream()));
            boolean isFirstLineParsed = false;
            while (true) {
                String line = bufferedReader.readLine();
                if (Objects.isNull(line)) {
                    break;
                }
                log.debug("line:{}", line);
                if (isFirstLine(line) && isFirstLineParsed == false) { // GET, POST만 지원, 나머지는 안받음
                    parseHttpRequestInfo(line);
                    isFirstLineParsed = true;
                } else if (isEndLine(line)) {
                    break;
                } else {
                    parseHeader(line);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public String getMethod() {
        return this.method;
    }

    @Override
    public String getParameter(String name) {
        return parameterMap.get(name);
    }

    @Override
    public Map<String, String> getParameterMap() {
        return this.parameterMap;
    }

    @Override
    public String getHeader(String name) {
        return headerMap.get(name);
    }

    @Override
    public void setAttribute(String name, Object o) {
        attributeMap.put(name, o);
    }

    @Override
    public Object getAttribute(String name) {
        return attributeMap.get(name);
    }

    @Override
    public String getRequestURI() {
        return this.requestURI;
    }

    private boolean isFirstLine(String line) {
        if (line.toUpperCase().contains("GET") || line.toUpperCase().contains("POST")) {
            return true;
        }
        return false;
    }

    private boolean isEndLine(String s) {
        return s == null || s.isEmpty();
    }

    private void parseHttpRequestInfo(String line) {
        String[] lines = line.split(" "); // ["GET", "/index.html?id=...", "HTTP/1.1"]
        this.method = lines[0]; // GET
        String[] lines2 = lines[1].split("\\?"); //["/index.html" "id=marco&age=40&name=마르코"]
        this.requestURI = lines2[0]; // /index.html"

        if(lines2.length > 1) {
            String[] params = lines2[1].split("&"); // ["id=marco" "age=40" "name=마르코"]
            for (String param : params) {
                String[] keyValue = param.split("=");
                if(keyValue.length == 2) {
                    this.parameterMap.put(keyValue[0], keyValue[1]);
                }
            }
        }
    }

    private void parseHeader(String line) {
        if ((line != null && !line.isEmpty())) {
            String[] headerParts = line.split(":", 2);
            if (headerParts.length == 2) {
                String key = headerParts[0].trim();
                String value = headerParts[1].trim();
                this.headerMap.put(key, value);
            }
        }
    }

}