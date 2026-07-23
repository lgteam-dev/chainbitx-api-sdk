package com.chainbitx.api.model.ws;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class MarketTrade {
    private String symbol;
    private Long time;
    @JSONField(name = "isBuy")
    private Boolean buy;
    private BigDecimal price;
    private BigDecimal amount;
}
