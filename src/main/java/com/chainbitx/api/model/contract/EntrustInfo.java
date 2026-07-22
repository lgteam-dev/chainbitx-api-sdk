package com.chainbitx.api.model.contract;

import lombok.Data;

/**
 * 委托订单信息
 */
@Data
public class EntrustInfo {
    
    /**
     * 委托订单ID
     */
    private String id;
    
    /**
     * 用户ID
     */
    private String userId;
    
    /**
     * 合约ID
     */
    private String contractId;
    
    /**
     * 子币名称（如：BTC）
     */
    private String childCoinName;
    
    /**
     * 母币名称（如：USDT）
     */
    private String motherCoinName;
    
    /**
     * 方向：0-看多，1-看空
     */
    private Integer direction;
    
    /**
     * 交易类型：0-限价，1-市价
     */
    private Integer tradeType;
    
    /**
     * 委托类型：0-普通委托，1-计划委托
     */
    private Integer entrustType;
    
    /**
     * 订单状态：0-委托中
     */
    private Integer tradeStatus;
    
    /**
     * 委托价格
     */
    private String entrustPrice;
    
    /**
     * 委托数量
     */
    private String entrustAmount;
    
    /**
     * 触发价格（计划委托）
     */
    private String triggerPrice;
    
    /**
     * 杠杆倍数
     */
    private Integer multiple;
    
    /**
     * 计价类型：0-母币，1-子币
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
     * 止盈价格
     */
    private String takeProfitPrice;
    
    /**
     * 止损价格
     */
    private String stopLossPrice;
    
    /**
     * 保证金
     */
    private String earnestMoney;
    
    /**
     * 手续费
     */
    private String commissionCharge;
    
    /**
     * 交易总额
     */
    private String totalTransaction;
    
    /**
     * 子币数量
     */
    private String childCoinAmount;
    
    /**
     * 母币数量
     */
    private String motherCoinAmount;
    
    /**
     * 当前市场价格
     */
    private String marketPrice;

    /** 是否止盈止损：0-无，1-止盈，2-止损，3-止盈止损。 */
    private Integer limitIs;

    /** 合约单位。 */
    private String unit;

    /** 下单时可兑换的子币数量。 */
    private String equivalenceAmount;

    /** 下单时真实数量。 */
    private String realAmount;

    /** 止损数量。 */
    private String stopLossAmount;

    /** 止盈数量。 */
    private String takeProfitAmount;

    /** 成交均价。 */
    private String tradePriceAvg;

    /** 持仓 ID。 */
    private Long depotId;

    /** 可平数量。 */
    private String canCloseAmount;

    /** 委托来源。 */
    private Integer source;

    /** 委托来源名称。 */
    private String sourceName;

    /** 移动止盈止损市场价。 */
    private String moveTakeProfitStopLossPrice;
    
    /**
     * 创建时间（时间戳）
     */
    private String createTime;
    
    /**
     * 更新时间（时间戳）
     */
    private String updateTime;

    /** 跟单项目 ID；普通合约委托为空。 */
    private String projectId;

    /** 单据类型：0-带单，1-跟单。 */
    private Integer main;
}

