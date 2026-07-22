package com.chainbitx.api.exception;

/**
 * SDK 请求、HTTP 响应或响应反序列化失败时抛出的异常。
 */
public class ChainBitXApiException extends RuntimeException {

    private final Integer httpStatus;
    private final String responseBody;

    public ChainBitXApiException(String message) {
        this(message, null, null, null);
    }

    public ChainBitXApiException(String message, Throwable cause) {
        this(message, null, null, cause);
    }

    public ChainBitXApiException(String message, Integer httpStatus) {
        this(message, httpStatus, null, null);
    }

    public ChainBitXApiException(String message, Integer httpStatus, Throwable cause) {
        this(message, httpStatus, null, cause);
    }

    public ChainBitXApiException(String message, Integer httpStatus, String responseBody) {
        this(message, httpStatus, responseBody, null);
    }

    public ChainBitXApiException(String message, Integer httpStatus, String responseBody, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
        this.responseBody = responseBody;
    }

    public Integer getHttpStatus() {
        return httpStatus;
    }

    public String getResponseBody() {
        return responseBody;
    }
}
