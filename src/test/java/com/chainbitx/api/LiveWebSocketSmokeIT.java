package com.chainbitx.api;

import com.chainbitx.api.config.WebSocketConfig;
import com.chainbitx.api.model.ws.KlinePeriod;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 需要显式启用的 ChainBitX 公开 WebSocket 线上验收测试。
 */
class LiveWebSocketSmokeIT {

    @Test
    @EnabledIfEnvironmentVariable(named = "CHAINBITX_LIVE_WS", matches = "true")
    void receivesEveryPublicMarketStream() throws Exception {
        Set<String> received = ConcurrentHashMap.newKeySet();
        CountDownLatch streams = new CountDownLatch(5);
        try (ChainBitXWebSocketClient client = new ChainBitXWebSocketClient(
                WebSocketConfig.builder()
                        .webSocketUrl(requiredEnv("CHAINBITX_WEBSOCKET_URL"))
                        .connectTimeout(10_000)
                        .build())) {
            client.subscribeKline("BTC-USDT", KlinePeriod.ONE_MINUTE,
                    event -> mark(received, streams, "kline"));
            client.subscribeTicker("BTC-USDT",
                    event -> mark(received, streams, "ticker"));
            client.subscribeAllTickers(
                    event -> mark(received, streams, "allTickers"));
            client.subscribeDepth("BTC-USDT", "0.1",
                    event -> mark(received, streams, "depth"));
            client.subscribeTrades("BTC-USDT",
                    event -> mark(received, streams, "trades"));
            client.connectBlocking();
            assertTrue(streams.await(60, TimeUnit.SECONDS),
                    () -> "Missing live streams: " + Set.of("kline", "ticker", "allTickers", "depth", "trades")
                            .stream().filter(stream -> !received.contains(stream)).toList());
        }
    }

    private static void mark(Set<String> received, CountDownLatch latch, String stream) {
        if (received.add(stream)) {
            latch.countDown();
        }
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required");
        }
        return value;
    }
}
