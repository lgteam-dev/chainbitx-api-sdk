package com.chainbitx.api.model.ws;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ContractKline {
    private Long id;
    private String symbol;
    private String period;
    private BigDecimal open;
    private BigDecimal close;
    private BigDecimal low;
    private BigDecimal high;
    private BigDecimal vol;
    private BigDecimal amount;
    private BigDecimal count;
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
