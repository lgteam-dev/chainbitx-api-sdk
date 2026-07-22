package com.chainbitx.api.model.contract;

import lombok.Data;

import java.math.BigDecimal;

/** 历史仓位关联的止盈止损记录。 */
@Data
public class DepotTakeLossInfo {
    private BigDecimal takeProfitPrice;
    private BigDecimal stopLossPrice;
    private BigDecimal amount;
    private BigDecimal motherAmount;
    private BigDecimal pnl;
    private BigDecimal price;
    private Long createTime;
    private Long cancelTime;
    private Long successTime;
    private Integer status;
    private Integer type;
    private Integer takeProfitType;
    private Integer triggerType;
}
