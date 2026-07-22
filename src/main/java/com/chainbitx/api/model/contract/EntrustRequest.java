package com.chainbitx.api.model.contract;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 委托下单请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EntrustRequest {
    
    /**
     * 合约ID
     */
    private Long contractId;
    
    /**
     * 方向：0-看多(做多)，1-看空(做空)
     */
    private Integer direction;
    
    /**
     * 交易类型：0-限价，1-市价
     */
    private Integer tradeType;
    
    /**
     * 委托价格（限价委托时必填）
     */
    private BigDecimal entrustPrice;
    
    /**
     * 委托数量
     */
    private BigDecimal entrustAmount;

    /** 下单时设置的止盈价（可选） */
    private BigDecimal takeProfitPrice;

    /** 下单时设置的止损价（可选） */
    private BigDecimal stopLossPrice;
    
    /**
     * 杠杆倍数（例如：10, 20, 50, 100, 125）
     */
    private Integer multiple;
    
    /**
     * 计价类型：0-母币计价，1-子币计价
     */
    private Integer denominatedUnit;
    
    /**
     * 仓位类型：0-逐仓，1-全仓
     */
    private Integer depotType;
    
    /**
     * 仓位模式：0-合仓，1-分仓
     */
    private Integer depotMode;
    
    /**
     * 委托类型：0-普通委托，1-计划委托
     */
    private Integer entrustType;
    
    /**
     * 触发价格（计划委托时必填）
     */
    private BigDecimal triggerPrice;
    
    /**
     * 加仓仓位ID（加仓时使用）
     */
    private Long joinDepotId;

    /** 止损比例（可选） */
    private BigDecimal stopLossRate;

    /** 止盈比例（可选） */
    private BigDecimal takeProfitRate;

    /** 跟单项目 ID；不传表示普通合约账户。 */
    private Long projectId;
}

