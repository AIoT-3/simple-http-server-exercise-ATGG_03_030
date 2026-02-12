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
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@Slf4j
public class HttpRequestImpl implements HttpRequest {

    private final Socket client;
    private int contentLength = 0;
    private final Map<String,Object> headerMap = new HashMap<>();
    private final Map<String,Object> attributeMap = new HashMap<>();
    private final static String KEY_HTTP_METHOD = "HTTP-METHOD";
    private final static String KEY_QUERY_PARAM_MAP = "HTTP-QUERY-PARAM-MAP";
    private final static String KEY_REQUEST_PATH="HTTP-REQUEST-PATH";
    private final static String HEADER_DELIMER=":";

    public HttpRequestImpl(Socket socket) {
        this.client = socket;
        initialize();
    }

    private void initialize() {

        try{
            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(client.getInputStream()));

            while (true) {
                String line = bufferedReader.readLine();
                log.debug("line:{}", line);

                if (isFirstLine(line)) {
                    parseHttpRequestInfo(line);
                }else if (isEndLine(line)){
                    if(this.contentLength > 0) {
                        char[] bodyChars = new char[contentLength];
                        bufferedReader.read(bodyChars, 0, contentLength);
                        parseBody(new String(bodyChars));
                    }
                    break;
                }else{
                    parseHeader(line);
                }
            }
        } catch (IOException ex) {
            throw new RuntimeException(ex);
        }


    }

    @Override
    public String getMethod() {
        return String.valueOf(headerMap.get(KEY_HTTP_METHOD));
    }
    @Override
    public String getParameter(String name) {
        return String.valueOf(getParameterMap().get(name));
    }

    @Override
    public Map<String, String> getParameterMap() {
        return (Map<String, String>) headerMap.get(KEY_QUERY_PARAM_MAP);
    }

    @Override
    public String getHeader(String name) {

        switch (name.toLowerCase()) {
            case "charset" -> {
                String content = (String) headerMap.get("Content-Type"); // application/x-www-form-urlencoded; charset=UTF-8%s
                if (content != null && content.contains("charset")) {
                    int charsetIndex = content.indexOf("charset");
                    String charset = content.substring(charsetIndex);
                    String[] value = charset.split("="); // [charset, UTF-8]
                    if (value.length > 1) {
                        return value[1].trim();
                    }
                }
            }
            default -> {
                String value = (String) headerMap.get(name);
                if (value != null) {
                    return value;
                }
            }
        }
        return null;
    }
    @Override
    public void setAttribute(String name, Object o) {
        attributeMap.put(name,o);
    }
    @Override
    public Object getAttribute(String name) {
        return attributeMap.get(name);
    }
    @Override
    public String getRequestURI() {
        return String.valueOf(headerMap.get(KEY_REQUEST_PATH));
    }

    private boolean isFirstLine(String line){
        if(Objects.isNull(line)){
            return false;
        }
        if( line.toUpperCase().indexOf("GET") > -1 || line.toUpperCase().indexOf("POST") > -1 ){
            return true;
        }
        return false;
    }

    private boolean isEndLine(String s){
        return Objects.isNull(s) || s.equals("") ? true : false;
    }

    private void parseHeader(String s){
        String[] hStr = s.split(HEADER_DELIMER);
        String key = hStr[0].trim();
        String value = hStr[1].trim();

        if(Objects.nonNull(key) && key.length()>0) {
            headerMap.put(key, value);
        }

        if(key.equals("Content-Length")) {
            contentLength = Integer.parseInt(value);
        }
    }

    private void parseHttpRequestInfo(String s) {
        String arr[] = s.split(" "); // ["POST" "/register.html" "HTTP/1.1"]
        //http method parse
        if (arr.length > 0) {
            headerMap.put(KEY_HTTP_METHOD, s.split(" ")[0]); //POST
        }
        //query parameter parse
        if (arr.length > 2) {
            Map<String, String> queryMap = new HashMap<>();
            int questionIndex = arr[1].indexOf("?");
            String httpRequestPath;

            if(questionIndex>0){
                httpRequestPath = arr[1].substring(0, questionIndex);
            }else{
                httpRequestPath = arr[1]; // "/register.html"
            }

            String queryString = arr[1].substring(questionIndex + 1, arr[1].length());

            if (Objects.nonNull(queryString) && !httpRequestPath.equals(queryString) ) {
                String qarr[] = queryString.split("&");
                for (String q : qarr) {
                    String key = q.split("=")[0];
                    String value = q.split("=")[1];
                    log.debug("key:{},value={}", key, value);
                    queryMap.put(key.trim(), value.trim());
                }
            }

            //path 설정
            headerMap.put(KEY_REQUEST_PATH, httpRequestPath);

            //queryMap 설정
            headerMap.put(KEY_QUERY_PARAM_MAP, queryMap);
        }
    }

    private void parseBody(String line) {
        Map<String, String> queryMap = (Map<String, String>) headerMap.get(KEY_QUERY_PARAM_MAP);
        if(queryMap == null) {
            queryMap = new HashMap<>();
        }
        String[] bodyInfo = line.split("&"); // [ userId=marco userPassword=12345 userEemail=marco@nhnacademy.com ]
        for(String eachInfo : bodyInfo) {
            String[] keyValue = eachInfo.split("="); // [userId, marco]
            String key = keyValue[0].trim();
            String value = URLDecoder.decode(keyValue[1].trim(), StandardCharsets.UTF_8);
            log.debug("key:{},value={}", key, value);
            queryMap.put(key, value);
        }
        headerMap.put(KEY_QUERY_PARAM_MAP, queryMap);
    }

}
