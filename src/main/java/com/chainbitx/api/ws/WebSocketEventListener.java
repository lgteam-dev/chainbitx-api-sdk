package com.chainbitx.api.ws;

import com.chainbitx.api.model.ws.MarketEvent;

/**
 * WebSocket 连接级生命周期回调。
 */
public interface WebSocketEventListener {

    default void onConnected() {
    }

    default void onDisconnected(int statusCode, String reason) {
    }

    default void onMessage(MarketEvent<Object> event) {
    }

    default void onError(Throwable error) {
    }
}
