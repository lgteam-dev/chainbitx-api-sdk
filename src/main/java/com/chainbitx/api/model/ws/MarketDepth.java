package com.chainbitx.api.model.ws;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 指定价格精度的全量订单簿快照。
 */
@Data
public class MarketDepth {
    private String symbol;
    private BigDecimal indexPrice;
    private BigDecimal lastPrice;
    private String interval;
    private BigDecimal increase;
    private List<DepthLevel> asks;
    private List<DepthLevel> bids;
}
