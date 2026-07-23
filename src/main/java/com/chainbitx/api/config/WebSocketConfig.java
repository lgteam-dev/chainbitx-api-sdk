package com.chainbitx.api.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ChainBitX WebSocket 连接配置。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WebSocketConfig {

    public static final String DEFAULT_WEBSOCKET_URL = "wss://www.chainbitx.com/websocket";

    @Builder.Default
    private String webSocketUrl = DEFAULT_WEBSOCKET_URL;

    @Builder.Default
    private int connectTimeout = 10_000;

    @Builder.Default
    private int heartbeatInterval = 30_000;

    @Builder.Default
    private boolean autoReconnect = true;

    @Builder.Default
    private int reconnectInitialDelay = 1_000;

    @Builder.Default
    private int reconnectMaxDelay = 30_000;
}
