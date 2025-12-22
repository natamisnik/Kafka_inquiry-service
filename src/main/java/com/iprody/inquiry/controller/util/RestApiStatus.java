package com.iprody.inquiry.controller.util;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class RestApiStatus {

    public static final String OK = "200";
    public static final String BAD_REQUEST = "400";
    public static final String NOT_FOUND = "404";
    public static final String UNAUTHORIZED = "401";
    public static final String INTERNAL_SERVER_ERROR = "500";
}
