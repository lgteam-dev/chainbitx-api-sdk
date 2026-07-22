package com.chainbitx.api.model.contract;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 限价平仓请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LimitCloseRequest {
    
    /**
     * 仓位ID
     */
    private Long depotId;
    
    /**
     * 平仓数量（子币数量，如BTC）
     */
    private BigDecimal closeAmount;
    
    /**
     * 平仓价格
     */
    private BigDecimal closePrice;

    /** 跟单项目 ID；跟单仓位平仓时必传。 */
    private Long projectId;
}

