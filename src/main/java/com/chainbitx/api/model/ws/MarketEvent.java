package com.chainbitx.api.model.ws;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * ChainBitX WebSocket 消息信封。
 */
@Data
@AllArgsConstructor
public class MarketEvent<T> {
    private String type;
    private String key;
    private T data;
}
