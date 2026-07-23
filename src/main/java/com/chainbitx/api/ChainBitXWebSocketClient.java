package com.chainbitx.api;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.chainbitx.api.config.WebSocketConfig;
import com.chainbitx.api.exception.ChainBitXWebSocketException;
import com.chainbitx.api.model.ws.ContractKline;
import com.chainbitx.api.model.ws.DepthLevel;
import com.chainbitx.api.model.ws.KlinePeriod;
import com.chainbitx.api.model.ws.MarketDepth;
import com.chainbitx.api.model.ws.MarketEvent;
import com.chainbitx.api.model.ws.MarketTicker;
import com.chainbitx.api.model.ws.MarketTrade;
import com.chainbitx.api.ws.MarketSubscription;
import com.chainbitx.api.ws.WebSocketEventListener;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * ChainBitX 公开行情 WebSocket 客户端。
 * <p>
 * 支持在建立连接前注册订阅；连接断开并重连后，会自动恢复所有有效订阅。
 */
public final class ChainBitXWebSocketClient implements AutoCloseable {

    private static final String TYPE_TOPIC = "TOPIC";
    private static final String PING = "ping";
    private static final String PONG = "pong";

    private final WebSocketConfig config;
    private final WebSocketEventListener eventListener;
    private final ExecutorService httpExecutor;
    private final ScheduledExecutorService scheduler;
    private final HttpClient httpClient;
    private final Map<String, CopyOnWriteArrayList<Registration<?>>> subscriptions = new ConcurrentHashMap<>();
    private final AtomicReference<WebSocket> webSocket = new AtomicReference<>();
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final AtomicBoolean reconnectScheduled = new AtomicBoolean(false);
    private final AtomicInteger reconnectAttempts = new AtomicInteger(0);
    private final Object connectLock = new Object();
    private volatile CompletableFuture<Void> connectFuture;

    public ChainBitXWebSocketClient() {
        this(WebSocketConfig.builder().build(), new WebSocketEventListener() { });
    }

    public ChainBitXWebSocketClient(WebSocketConfig config) {
        this(config, new WebSocketEventListener() { });
    }

    public ChainBitXWebSocketClient(WebSocketConfig config, WebSocketEventListener eventListener) {
        this.config = validatedCopy(config);
        this.eventListener = Objects.requireNonNull(eventListener, "eventListener must not be null");
        this.httpExecutor = Executors.newCachedThreadPool(Thread.ofPlatform()
                .daemon(true).name("chainbitx-ws-http-", 0).factory());
        this.scheduler = Executors.newSingleThreadScheduledExecutor(Thread.ofPlatform()
                .daemon(true).name("chainbitx-ws-scheduler-", 0).factory());
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(this.config.getConnectTimeout()))
                .executor(httpExecutor)
                .build();
        scheduler.scheduleWithFixedDelay(this::sendHeartbeat,
                this.config.getHeartbeatInterval(), this.config.getHeartbeatInterval(), TimeUnit.MILLISECONDS);
    }

    /**
     * 建立 WebSocket 连接。已连接或正在连接时重复调用不会创建额外连接。
     */
    public CompletableFuture<Void> connect() {
        if (closed.get()) {
            return CompletableFuture.failedFuture(new IllegalStateException("WebSocket client is closed"));
        }
        if (isConnected()) {
            return CompletableFuture.completedFuture(null);
        }
        synchronized (connectLock) {
            if (connectFuture != null && !connectFuture.isDone()) {
                return connectFuture;
            }
            CompletableFuture<Void> result = new CompletableFuture<>();
            connectFuture = result;
            ConnectionListener listener = new ConnectionListener(result);
            httpClient.newWebSocketBuilder()
                    .connectTimeout(Duration.ofMillis(config.getConnectTimeout()))
                    .buildAsync(URI.create(config.getWebSocketUrl()), listener)
                    .whenComplete((socket, error) -> {
                        if (error != null) {
                            ChainBitXWebSocketException failure = new ChainBitXWebSocketException(
                                    "Unable to connect to " + config.getWebSocketUrl(), unwrap(error));
                            result.completeExceptionally(failure);
                            notifyError(failure);
                            scheduleReconnect();
                        }
                    });
            return result;
        }
    }

    /**
     * 建立 WebSocket 连接，并在配置的连接超时时间内同步等待结果。
     */
    public void connectBlocking() {
        try {
            connect().get(config.getConnectTimeout() + 1_000L, TimeUnit.MILLISECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ChainBitXWebSocketException("Interrupted while connecting", exception);
        } catch (ExecutionException exception) {
            Throwable cause = unwrap(exception);
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new ChainBitXWebSocketException("Unable to connect", cause);
        } catch (TimeoutException exception) {
            throw new ChainBitXWebSocketException("WebSocket connection timed out", exception);
        }
    }

    public boolean isConnected() {
        return webSocket.get() != null;
    }

    public boolean isClosed() {
        return closed.get();
    }

    public MarketSubscription subscribeKline(String symbol, KlinePeriod period,
                                              Consumer<MarketEvent<ContractKline>> consumer) {
        Objects.requireNonNull(period, "period must not be null");
        return subscribe("market." + normalizeSymbol(symbol) + "." + period.getCode() + ".kline_n",
                ChainBitXWebSocketClient::parseKline, consumer);
    }

    public MarketSubscription subscribeTicker(String symbol,
                                               Consumer<MarketEvent<MarketTicker>> consumer) {
        return subscribe("market." + normalizeSymbol(symbol) + ".kline_n",
                raw -> parseTicker(raw, true), consumer);
    }

    public MarketSubscription subscribeAllTickers(Consumer<MarketEvent<MarketTicker>> consumer) {
        return subscribe("market.kline_n", raw -> parseTicker(raw, false), consumer);
    }

    public MarketSubscription subscribeDepth(String symbol, String interval,
                                              Consumer<MarketEvent<MarketDepth>> consumer) {
        String normalizedInterval = requireTopicPart(interval, "interval");
        return subscribe("market_" + normalizeSymbol(symbol) + "_" + normalizedInterval + "_depth_n",
                ChainBitXWebSocketClient::parseDepth, consumer);
    }

    public MarketSubscription subscribeTrades(String symbol,
                                               Consumer<MarketEvent<MarketTrade>> consumer) {
        return subscribe("market_" + normalizeSymbol(symbol) + "_trade",
                raw -> convert(raw, MarketTrade.class), consumer);
    }

    /**
     * 订阅任意服务端主题，不转换消息中的 data 载荷。
     */
    public MarketSubscription subscribeRaw(String topic, Consumer<MarketEvent<Object>> consumer) {
        return subscribe(requireTopic(topic), Function.identity(), consumer);
    }

    private <T> MarketSubscription subscribe(String topic, Function<Object, T> parser,
                                             Consumer<MarketEvent<T>> consumer) {
        if (closed.get()) {
            throw new IllegalStateException("WebSocket client is closed");
        }
        Objects.requireNonNull(consumer, "consumer must not be null");
        Registration<T> registration = new Registration<>(topic, parser, consumer);
        AtomicBoolean first = new AtomicBoolean(false);
        subscriptions.compute(topic, (key, registrations) -> {
            CopyOnWriteArrayList<Registration<?>> current = registrations;
            if (current == null) {
                current = new CopyOnWriteArrayList<>();
                first.set(true);
            }
            current.add(registration);
            return current;
        });
        if (first.get()) {
            sendCommand("SUBSCRIBE", topic);
        }
        return registration;
    }

    private void dispatch(String text) {
        JSONObject json;
        try {
            json = JSON.parseObject(text);
        } catch (Exception exception) {
            notifyError(new ChainBitXWebSocketException("Invalid WebSocket message: " + text, exception));
            return;
        }
        if (json == null) {
            return;
        }
        MarketEvent<Object> rawEvent = new MarketEvent<>(json.getString("type"), json.getString("key"), json.get("data"));
        try {
            eventListener.onMessage(rawEvent);
        } catch (Exception exception) {
            notifyError(exception);
        }
        if (!TYPE_TOPIC.equalsIgnoreCase(rawEvent.getType()) || rawEvent.getKey() == null) {
            return;
        }
        List<Registration<?>> registrations = subscriptions.get(rawEvent.getKey());
        if (registrations == null) {
            return;
        }
        registrations.forEach(registration -> registration.deliver(rawEvent));
    }

    private void sendCommand(String command, String topic) {
        JSONObject data = new JSONObject();
        data.put("topic", topic);
        JSONObject request = new JSONObject();
        request.put("cmd", command);
        request.put("data", data);
        sendText(JSON.toJSONString(request));
    }

    private void sendText(String text) {
        WebSocket socket = webSocket.get();
        if (socket == null) {
            return;
        }
        socket.sendText(text, true).whenComplete((ignored, error) -> {
            if (error != null) {
                notifyError(new ChainBitXWebSocketException("Unable to send WebSocket message", unwrap(error)));
            }
        });
    }

    private void sendHeartbeat() {
        if (!closed.get() && isConnected()) {
            sendText(PING);
        }
    }

    private void scheduleReconnect() {
        if (closed.get() || !config.isAutoReconnect() || isConnected()
                || !reconnectScheduled.compareAndSet(false, true)) {
            return;
        }
        int attempt = reconnectAttempts.getAndIncrement();
        long multiplier = 1L << Math.min(attempt, 20);
        long delay = Math.min(config.getReconnectMaxDelay(), config.getReconnectInitialDelay() * multiplier);
        scheduler.schedule(() -> {
            reconnectScheduled.set(false);
            if (!closed.get() && !isConnected()) {
                connect();
            }
        }, delay, TimeUnit.MILLISECONDS);
    }

    private void disconnected(WebSocket socket, int statusCode, String reason) {
        if (!webSocket.compareAndSet(socket, null)) {
            return;
        }
        try {
            eventListener.onDisconnected(statusCode, reason);
        } catch (Exception exception) {
            notifyError(exception);
        }
        scheduleReconnect();
    }

    private void notifyError(Throwable error) {
        try {
            eventListener.onError(error);
        } catch (Exception ignored) {
            // 用户回调异常不能终止 WebSocket 传输线程。
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        WebSocket socket = webSocket.getAndSet(null);
        if (socket != null) {
            try {
                socket.sendClose(WebSocket.NORMAL_CLOSURE, "client closed")
                        .get(1, TimeUnit.SECONDS);
            } catch (Exception exception) {
                socket.abort();
            }
        }
        subscriptions.values().forEach(registrations -> registrations.forEach(Registration::markClosed));
        subscriptions.clear();
        scheduler.shutdownNow();
        httpExecutor.shutdownNow();
    }

    private static WebSocketConfig validatedCopy(WebSocketConfig source) {
        Objects.requireNonNull(source, "config must not be null");
        String url = requireTopicPart(source.getWebSocketUrl(), "webSocketUrl");
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("webSocketUrl is invalid", exception);
        }
        if (!"ws".equalsIgnoreCase(uri.getScheme()) && !"wss".equalsIgnoreCase(uri.getScheme())) {
            throw new IllegalArgumentException("webSocketUrl must use ws or wss");
        }
        if (source.getConnectTimeout() <= 0 || source.getHeartbeatInterval() <= 0
                || source.getReconnectInitialDelay() <= 0 || source.getReconnectMaxDelay() <= 0) {
            throw new IllegalArgumentException("WebSocket timeouts and delays must be greater than 0");
        }
        if (source.getReconnectInitialDelay() > source.getReconnectMaxDelay()) {
            throw new IllegalArgumentException("reconnectInitialDelay must not exceed reconnectMaxDelay");
        }
        return WebSocketConfig.builder()
                .webSocketUrl(url)
                .connectTimeout(source.getConnectTimeout())
                .heartbeatInterval(source.getHeartbeatInterval())
                .autoReconnect(source.isAutoReconnect())
                .reconnectInitialDelay(source.getReconnectInitialDelay())
                .reconnectMaxDelay(source.getReconnectMaxDelay())
                .build();
    }

    private static String normalizeSymbol(String symbol) {
        String normalized = requireTopicPart(symbol, "symbol")
                .replace('/', '-').toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z0-9]+-[A-Z0-9]+")) {
            throw new IllegalArgumentException("symbol must look like BTC-USDT or BTC/USDT");
        }
        return normalized;
    }

    private static String requireTopic(String topic) {
        String value = requireTopicPart(topic, "topic");
        if (value.length() > 200 || value.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("topic is invalid");
        }
        return value;
    }

    private static String requireTopicPart(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.trim();
    }

    private static <T> T convert(Object raw, Class<T> type) {
        if (raw == null) {
            throw new ChainBitXWebSocketException("Topic payload is null for " + type.getSimpleName());
        }
        try {
            if (raw instanceof String string) {
                return JSON.parseObject(string, type);
            }
            return JSON.parseObject(JSON.toJSONString(raw), type);
        } catch (Exception exception) {
            throw new ChainBitXWebSocketException("Unable to parse " + type.getSimpleName(), exception);
        }
    }

    private static MarketDepth parseDepth(Object raw) {
        try {
            JSONArray values = raw instanceof JSONArray array
                    ? array
                    : JSON.parseArray(raw instanceof String string ? string : JSON.toJSONString(raw));
            if (values == null || values.size() < 7) {
                throw new IllegalArgumentException("expected seven depth fields");
            }
            MarketDepth depth = new MarketDepth();
            depth.setSymbol(values.getString(0));
            depth.setIndexPrice(values.getBigDecimal(1));
            depth.setLastPrice(values.getBigDecimal(2));
            depth.setInterval(values.getString(3));
            depth.setIncrease(values.getBigDecimal(4));
            depth.setAsks(parseDepthLevels(values.getJSONArray(5)));
            depth.setBids(parseDepthLevels(values.getJSONArray(6)));
            return depth;
        } catch (Exception exception) {
            throw new ChainBitXWebSocketException("Unable to parse MarketDepth", exception);
        }
    }

    private static List<DepthLevel> parseDepthLevels(JSONArray values) {
        List<DepthLevel> levels = new ArrayList<>();
        if (values == null) {
            return levels;
        }
        for (int index = 0; index < values.size(); index++) {
            JSONArray level = values.getJSONArray(index);
            if (level == null || level.size() < 3) {
                throw new IllegalArgumentException("invalid depth level at index " + index);
            }
            levels.add(new DepthLevel(level.getBigDecimal(0), level.getBigDecimal(1), level.getBigDecimal(2)));
        }
        return List.copyOf(levels);
    }

    private static ContractKline parseKline(Object raw) {
        String[] fields = compressedFields(raw, 19, "ContractKline");
        try {
            ContractKline kline = new ContractKline();
            kline.setId(longValue(fields[0]));
            kline.setSymbol(fields[1]);
            kline.setPeriod(fields[2]);
            kline.setOpen(decimal(fields[3]));
            kline.setClose(decimal(fields[4]));
            kline.setLow(decimal(fields[5]));
            kline.setHigh(decimal(fields[6]));
            kline.setVol(decimal(fields[7]));
            kline.setAmount(decimal(fields[8]));
            kline.setCount(decimal(fields[9]));
            kline.setTimeStamp(longValue(fields[10]));
            kline.setIncrease24H(emptyToNull(fields[11]));
            kline.setIndexPrice(emptyToNull(fields[12]));
            kline.setMinPrice24H(emptyToNull(fields[13]));
            kline.setMaxPrice24H(emptyToNull(fields[14]));
            kline.setVolPrice24H(emptyToNull(fields[15]));
            kline.setAmountPrice24H(emptyToNull(fields[16]));
            kline.setFundingRate(emptyToNull(fields[17]));
            kline.setFundingTime(emptyToNull(fields[18]));
            return kline;
        } catch (RuntimeException exception) {
            throw new ChainBitXWebSocketException("Unable to parse ContractKline", exception);
        }
    }

    private static MarketTicker parseTicker(Object raw, boolean detailed) {
        String[] fields = compressedFields(raw, detailed ? 11 : 7, "MarketTicker");
        try {
            MarketTicker ticker = new MarketTicker();
            ticker.setSymbol(fields[0]);
            ticker.setClose(decimal(fields[1]));
            ticker.setTimeStamp(longValue(fields[2]));
            ticker.setIncrease24H(emptyToNull(fields[3]));
            if (detailed) {
                ticker.setIndexPrice(emptyToNull(fields[4]));
                ticker.setMinPrice24H(emptyToNull(fields[5]));
                ticker.setMaxPrice24H(emptyToNull(fields[6]));
                ticker.setVolPrice24H(emptyToNull(fields[7]));
                ticker.setAmountPrice24H(emptyToNull(fields[8]));
                ticker.setFundingRate(emptyToNull(fields[9]));
                ticker.setFundingTime(emptyToNull(fields[10]));
            } else {
                ticker.setVolPrice24H(emptyToNull(fields[4]));
                ticker.setAmountPrice24H(emptyToNull(fields[5]));
                ticker.setIndexPrice(emptyToNull(fields[6]));
            }
            return ticker;
        } catch (RuntimeException exception) {
            throw new ChainBitXWebSocketException("Unable to parse MarketTicker", exception);
        }
    }

    private static String[] compressedFields(Object raw, int expected, String type) {
        String[] fields = Objects.toString(raw, "").split(",", -1);
        if (fields.length != expected) {
            throw new ChainBitXWebSocketException(
                    "Unable to parse " + type + ": expected " + expected + " fields but received " + fields.length);
        }
        return fields;
    }

    private static BigDecimal decimal(String value) {
        return value.isEmpty() ? null : new BigDecimal(value);
    }

    private static Long longValue(String value) {
        return value.isEmpty() ? null : Long.valueOf(value);
    }

    private static String emptyToNull(String value) {
        return value.isEmpty() ? null : value;
    }

    private static Throwable unwrap(Throwable error) {
        Throwable current = error;
        while ((current instanceof CompletionException || current instanceof ExecutionException)
                && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }

    private final class ConnectionListener implements WebSocket.Listener {
        private final CompletableFuture<Void> opened;
        private final StringBuilder fragments = new StringBuilder();

        private ConnectionListener(CompletableFuture<Void> opened) {
            this.opened = opened;
        }

        @Override
        public void onOpen(WebSocket socket) {
            if (closed.get()) {
                socket.sendClose(WebSocket.NORMAL_CLOSURE, "client closed");
                opened.completeExceptionally(new IllegalStateException("WebSocket client is closed"));
                return;
            }
            WebSocket previous = webSocket.getAndSet(socket);
            if (previous != null && previous != socket) {
                previous.abort();
            }
            reconnectAttempts.set(0);
            subscriptions.keySet().forEach(topic -> sendCommand("SUBSCRIBE", topic));
            try {
                eventListener.onConnected();
            } catch (Exception exception) {
                notifyError(exception);
            }
            opened.complete(null);
            socket.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket socket, CharSequence data, boolean last) {
            synchronized (fragments) {
                fragments.append(data);
                if (last) {
                    String text = fragments.toString();
                    fragments.setLength(0);
                    if (PING.equalsIgnoreCase(text)) {
                        socket.sendText(PONG, true);
                    } else if (!PONG.equalsIgnoreCase(text)) {
                        dispatch(text);
                    }
                }
            }
            socket.request(1);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletionStage<?> onClose(WebSocket socket, int statusCode, String reason) {
            disconnected(socket, statusCode, reason);
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public void onError(WebSocket socket, Throwable error) {
            notifyError(new ChainBitXWebSocketException("WebSocket transport error", error));
            disconnected(socket, -1, error.getMessage());
            opened.completeExceptionally(error);
        }
    }

    private final class Registration<T> implements MarketSubscription {
        private final String topic;
        private final Function<Object, T> parser;
        private final Consumer<MarketEvent<T>> consumer;
        private final AtomicBoolean registrationClosed = new AtomicBoolean(false);

        private Registration(String topic, Function<Object, T> parser, Consumer<MarketEvent<T>> consumer) {
            this.topic = topic;
            this.parser = parser;
            this.consumer = consumer;
        }

        private void deliver(MarketEvent<Object> rawEvent) {
            if (registrationClosed.get()) {
                return;
            }
            try {
                T parsed = parser.apply(rawEvent.getData());
                consumer.accept(new MarketEvent<>(rawEvent.getType(), rawEvent.getKey(), parsed));
            } catch (Exception exception) {
                notifyError(exception);
            }
        }

        private void markClosed() {
            registrationClosed.set(true);
        }

        @Override
        public String getTopic() {
            return topic;
        }

        @Override
        public boolean isClosed() {
            return registrationClosed.get();
        }

        @Override
        public void close() {
            if (!registrationClosed.compareAndSet(false, true)) {
                return;
            }
            AtomicBoolean empty = new AtomicBoolean(false);
            subscriptions.computeIfPresent(topic, (key, registrations) -> {
                registrations.remove(this);
                if (registrations.isEmpty()) {
                    empty.set(true);
                    return null;
                }
                return registrations;
            });
            if (empty.get()) {
                sendCommand("UNSUBSCRIBE", topic);
            }
        }
    }
}
