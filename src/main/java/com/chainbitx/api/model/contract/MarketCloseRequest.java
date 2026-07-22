package com.chainbitx.api.model.contract;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 市价平仓请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MarketCloseRequest {
    
    /**
     * 平仓类型：0-市价平仓（部分），1-市价全平
     */
    private Integer type;
    
    /**
     * 仓位ID
     */
    private Long depotId;
    
    /**
     * 平仓数量（子币数量，如BTC）
     * type=1时可以为null
     */
    private BigDecimal closeAmount;

    /** 跟单项目 ID；跟单仓位平仓时必传。 */
    private Long projectId;
}

