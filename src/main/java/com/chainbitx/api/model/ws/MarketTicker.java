package com.chainbitx.api.model.ws;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 合约最新价格及 24 小时行情汇总。
 */
@Data
public class MarketTicker {
    private String symbol;
    private BigDecimal close;
    private Long timeStamp;
    private String increase24H;
    private String indexPrice;
    private String minPrice24H;
    private String maxPrice24H;
    private String volPrice24H;
    private String amountPrice24H;
    private String fundingRate;
    private String fundingTime;
}
