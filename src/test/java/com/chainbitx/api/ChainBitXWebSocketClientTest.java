package com.chainbitx.api;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.chainbitx.api.config.WebSocketConfig;
import com.chainbitx.api.model.ws.KlinePeriod;
import com.chainbitx.api.model.ws.ContractKline;
import com.chainbitx.api.model.ws.MarketDepth;
import com.chainbitx.api.model.ws.MarketTrade;
import com.chainbitx.api.model.ws.MarketTicker;
import com.chainbitx.api.ws.MarketSubscription;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChainBitXWebSocketClientTest {

    private MockWebServer server;
    private RecordingServerSocket socket;
    private ChainBitXWebSocketClient client;

    @BeforeEach
    void startServer() throws IOException {
        server = new MockWebServer();
        socket = new RecordingServerSocket();
        server.enqueue(new MockResponse().withWebSocketUpgrade(socket));
        server.start();
    }

    @AfterEach
    void stopServer() throws IOException {
        if (client != null) {
            client.close();
        }
        server.close();
    }

    @Test
    void subscribesBeforeConnectAndParsesPublicMarketPayloads() throws Exception {
        CountDownLatch callbacks = new CountDownLatch(2);
        AtomicReference<MarketDepth> depthRef = new AtomicReference<>();
        AtomicReference<MarketTrade> tradeRef = new AtomicReference<>();
        client = newClient(false, 60_000, 50);

        client.subscribeDepth("btc/usdt", "0.1", event -> {
            depthRef.set(event.getData());
            callbacks.countDown();
        });
        client.subscribeTrades("BTC-USDT", event -> {
            tradeRef.set(event.getData());
            callbacks.countDown();
        });
        client.connectBlocking();

        Set<String> topics = readSubscriptionTopics(2);
        assertEquals(Set.of(
                "market_BTC-USDT_0.1_depth_n",
                "market_BTC-USDT_trade"), topics);

        socket.send("{\"type\":\"TOPIC\",\"key\":\"market_BTC-USDT_0.1_depth_n\","
                + "\"data\":[\"BTC/USDT\",89944.4,89935.2,\"0.1\",-0.0189,"
                + "[[89937.6,321616.86,3.576]],[[89935.1,796771.02,8.8594]]]}" );
        socket.send("{\"type\":\"TOPIC\",\"key\":\"market_BTC-USDT_trade\","
                + "\"data\":{\"symbol\":\"BTC-USDT\",\"time\":1784772000000,"
                + "\"isBuy\":true,\"price\":\"89935.2\",\"amount\":\"0.25\"}}" );
        assertTrue(callbacks.await(3, TimeUnit.SECONDS));
        assertEquals(new BigDecimal("89944.4"), depthRef.get().getIndexPrice());
        assertEquals(new BigDecimal("3.576"), depthRef.get().getAsks().getFirst().getQuantity());
        assertTrue(tradeRef.get().getBuy());
        assertEquals(new BigDecimal("89935.2"), tradeRef.get().getPrice());
    }

    @Test
    void exposesEveryPublicTopicAndKeepsOneServerSubscriptionPerTopic() throws Exception {
        client = newClient(false, 60_000, 50);
        MarketSubscription first = client.subscribeKline("BTC-USDT", KlinePeriod.ONE_MINUTE, event -> { });
        MarketSubscription second = client.subscribeKline("BTC-USDT", KlinePeriod.ONE_MINUTE, event -> { });
        client.subscribeTicker("ETH-USDT", event -> { });
        client.subscribeAllTickers(event -> { });
        client.connectBlocking();

        Set<String> topics = readSubscriptionTopics(3);
        assertEquals(Set.of(
                "market.BTC-USDT.1MIN.kline_n",
                "market.ETH-USDT.kline_n",
                "market.kline_n"), topics);
        assertEquals("market.BTC-USDT.1MIN.kline_n", first.getTopic());

        first.close();
        assertTrue(first.isClosed());
        assertFalse(socket.hasMessageWithin(200));
        second.close();
        JSONObject unsubscribe = JSON.parseObject(socket.takeMessage());
        assertEquals("UNSUBSCRIBE", unsubscribe.getString("cmd"));
        assertEquals("market.BTC-USDT.1MIN.kline_n", unsubscribe.getJSONObject("data").getString("topic"));
    }

    @Test
    void parsesCompressedKlineAndTickerChannelsUsedInProduction() throws Exception {
        CountDownLatch callbacks = new CountDownLatch(3);
        AtomicReference<ContractKline> klineRef = new AtomicReference<>();
        AtomicReference<MarketTicker> tickerRef = new AtomicReference<>();
        AtomicReference<MarketTicker> allTickerRef = new AtomicReference<>();
        client = newClient(false, 60_000, 50);
        client.subscribeKline("BTC-USDT", KlinePeriod.ONE_MINUTE, event -> {
            klineRef.set(event.getData());
            callbacks.countDown();
        });
        client.subscribeTicker("BTC-USDT", event -> {
            tickerRef.set(event.getData());
            callbacks.countDown();
        });
        client.subscribeAllTickers(event -> {
            allTickerRef.set(event.getData());
            callbacks.countDown();
        });
        client.connectBlocking();
        readSubscriptionTopics(3);

        socket.send(topicMessage("market.BTC-USDT.1MIN.kline_n",
                "1784772000000,BTC-USDT,1MIN,89900,89935.2,89800,90000,12.5,1120000,99,"
                        + "1784772000123,0.012,89940,88000,91000,350,31000000,0.0001,1784800800000"));
        socket.send(topicMessage("market.BTC-USDT.kline_n",
                "BTC-USDT,89935.2,1784772000123,0.012,89940,88000,91000,350,31000000,0.0001,1784800800000"));
        socket.send(topicMessage("market.kline_n",
                "ETH-USDT,3500.5,1784772000123,-0.005,1200,4200000,3501"));

        assertTrue(callbacks.await(3, TimeUnit.SECONDS));
        assertEquals(new BigDecimal("89900"), klineRef.get().getOpen());
        assertEquals("0.0001", klineRef.get().getFundingRate());
        assertEquals("91000", tickerRef.get().getMaxPrice24H());
        assertEquals("4200000", allTickerRef.get().getAmountPrice24H());
    }

    @Test
    void answersServerPingAndSendsPeriodicHeartbeat() throws Exception {
        client = newClient(false, 50, 50);
        client.connectBlocking();

        socket.send("ping");
        assertEquals("pong", socket.takeMessage());
        assertEquals("ping", socket.takeMessage());
    }

    @Test
    void reconnectsAndRestoresActiveTopics() throws Exception {
        RecordingServerSocket reconnectedSocket = new RecordingServerSocket();
        server.enqueue(new MockResponse().withWebSocketUpgrade(reconnectedSocket));
        client = newClient(true, 60_000, 50);
        client.subscribeTrades("BTC-USDT", event -> { });
        client.connectBlocking();
        assertEquals("market_BTC-USDT_trade", topicOf(socket.takeMessage()));

        socket.close(1012, "restart");
        assertTrue(reconnectedSocket.awaitOpen());
        assertEquals("market_BTC-USDT_trade", topicOf(reconnectedSocket.takeMessage()));
        assertTrue(client.isConnected());
    }

    @Test
    void validatesConfigurationAndSymbols() {
        assertThrows(IllegalArgumentException.class, () -> new ChainBitXWebSocketClient(
                WebSocketConfig.builder().webSocketUrl("https://www.chainbitx.com/websocket").build()));
        client = newClient(false, 60_000, 50);
        assertThrows(IllegalArgumentException.class,
                () -> client.subscribeTrades("BTCUSDT", event -> { }));
    }

    @Test
    void closingClientClosesItsSubscriptionHandles() {
        client = newClient(false, 60_000, 50);
        MarketSubscription subscription = client.subscribeTrades("BTC-USDT", event -> { });

        client.close();

        assertTrue(subscription.isClosed());
    }

    private ChainBitXWebSocketClient newClient(boolean reconnect, int heartbeat, int reconnectDelay) {
        String url = server.url("/websocket").toString().replaceFirst("^http", "ws");
        return new ChainBitXWebSocketClient(WebSocketConfig.builder()
                .webSocketUrl(url)
                .connectTimeout(2_000)
                .heartbeatInterval(heartbeat)
                .autoReconnect(reconnect)
                .reconnectInitialDelay(reconnectDelay)
                .reconnectMaxDelay(reconnectDelay)
                .build());
    }

    private Set<String> readSubscriptionTopics(int count) throws InterruptedException {
        List<String> topics = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            String message = socket.takeMessage();
            JSONObject json = JSON.parseObject(message);
            assertEquals("SUBSCRIBE", json.getString("cmd"));
            topics.add(json.getJSONObject("data").getString("topic"));
        }
        return Set.copyOf(topics);
    }

    private static String topicOf(String message) {
        return JSON.parseObject(message).getJSONObject("data").getString("topic");
    }

    private static String topicMessage(String topic, String data) {
        return JSON.toJSONString(new com.chainbitx.api.model.ws.MarketEvent<>("TOPIC", topic, data));
    }

    private static final class RecordingServerSocket extends WebSocketListener {
        private final BlockingQueue<String> messages = new LinkedBlockingQueue<>();
        private final CountDownLatch open = new CountDownLatch(1);
        private volatile WebSocket webSocket;

        @Override
        public void onOpen(WebSocket webSocket, Response response) {
            this.webSocket = webSocket;
            open.countDown();
        }

        @Override
        public void onMessage(WebSocket webSocket, String text) {
            messages.add(text);
        }

        @Override
        public void onClosing(WebSocket webSocket, int code, String reason) {
            webSocket.close(code, reason);
        }

        private boolean awaitOpen() throws InterruptedException {
            return open.await(3, TimeUnit.SECONDS);
        }

        private void send(String text) throws InterruptedException {
            assertTrue(awaitOpen());
            assertTrue(webSocket.send(text));
        }

        private void close(int code, String reason) {
            assertNotNull(webSocket);
            webSocket.close(code, reason);
        }

        private String takeMessage() throws InterruptedException {
            String message = messages.poll(3, TimeUnit.SECONDS);
            assertNotNull(message, "Timed out waiting for a client WebSocket message");
            return message;
        }

        private boolean hasMessageWithin(long timeoutMillis) throws InterruptedException {
            return messages.poll(timeoutMillis, TimeUnit.MILLISECONDS) != null;
        }
    }
}
