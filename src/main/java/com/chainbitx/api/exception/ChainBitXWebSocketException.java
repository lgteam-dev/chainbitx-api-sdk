package com.chainbitx.api.exception;

/**
 * WebSocket 连接失败或行情消息无法处理时抛出的异常。
 */
public class ChainBitXWebSocketException extends RuntimeException {

    public ChainBitXWebSocketException(String message) {
        super(message);
    }

    public ChainBitXWebSocketException(String message, Throwable cause) {
        super(message, cause);
    }
}
