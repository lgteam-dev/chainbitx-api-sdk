package com.chainbitx.api.ws;

/**
 * 有效的主题订阅句柄。关闭后会移除对应监听器；当该主题没有其他本地监听器时，
 * 同时向服务端发送取消订阅指令。
 */
public interface MarketSubscription extends AutoCloseable {
    String getTopic();

    boolean isClosed();

    @Override
    void close();
}
