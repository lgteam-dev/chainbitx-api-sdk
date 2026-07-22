package com.chainbitx.api.model.contract;

import lombok.Data;

/**
 * 仓位信息
 */
@Data
public class DepotInfo {
    
    /**
     * 仓位ID
     */
    private String id;
    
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
     * 仓位类型：0-逐仓，1-全仓
     */
    private Integer depotType;
    
    /**
     * 仓位模式：0-合仓，1-分仓
     */
    private Integer depotMode;
    
    /**
     * 杠杆倍数
     */
    private Integer multiple;
    
    /**
     * 持仓数量
     */
    private String holdAmount;
    
    /**
     * 未完成持仓数量
     */
    private String unfinishedHoldAmount;
    
    /**
     * 已完成持仓数量
     */
    private String finishedHoldAmount;
    
    /**
     * 剩余持仓数量
     */
    private String remainHoldAmount;
    
    /**
     * 子币数量
     */
    private String childCoinAmount;
    
    /**
     * 母币数量
     */
    private String motherCoinAmount;
    
    /**
     * 未完成持仓数量（母币）
     */
    private String unfinishedHoldAmountMotherCoin;
    
    /**
     * 剩余持仓数量（母币）
     */
    private String remainHoldAmountMotherCoin;
    
    /**
     * 开仓价格
     */
    private String openDepotPrice;
    
    /**
     * 平均开仓价格
     */
    private String openPriceAvg;

    /** 平仓均价 */
    private String closePriceAvg;
    
    /**
     * 当前市场价格
     */
    private String marketPrice;
    
    /**
     * 预估强平价格
     */
    private String estimateForcedCloseDepotPrice;
    
    /**
     * 止盈价格
     */
    private String takeProfitPrice;
    
    /**
     * 止损价格
     */
    private String stopLossPrice;
    
    /**
     * 止盈数量
     */
    private String takeProfitAmount;
    
    /**
     * 止损数量
     */
    private String stopLossAmount;
    
    /**
     * 当前保证金
     */
    private String earnestMoney;

    /** 保证金率 */
    private String earnestMoneyRate;
    
    /**
     * 初始保证金
     */
    private String moneyInit;
    
    /**
     * 最大可减少保证金
     */
    private String maxReduceMoney;
    
    /**
     * 未实现盈亏
     */
    private String profitLoss;
    
    /**
     * 收益率
     */
    private String incomeRate;
    
    /**
     * 风险率
     */
    private String riskRate;

    /** 币对名称（如：BTC/USDT） */
    private String coinsName;

    /** 是否止盈止损：0-无，1-止盈，2-止损，3-止盈止损 */
    private Integer limitIs;

    /** 母币已完成数量 */
    private String motherFinishedHoldAmount;

    /** 最大持仓量（母币） */
    private String motherHoldAmount;

    /** 是否跟随：0-未跟随，1-已跟随 */
    private Integer follow;

    /** 止盈止损订单数量 */
    private Long takeLossNum;

    /** 回报率 */
    private String returnRate;

    /** 累计平仓手续费 */
    private String closeFee;

    /** 累计资金费，收入为正、支出为负 */
    private String fundingFee;

    /** 累计开仓手续费 */
    private String openDepotFee;

    /** 已实现盈亏 */
    private String finishedProfitLoss;

    /**
     * 展示型自动减仓风险等级：1-4，基于未实现盈利与实际仓位权益估算；不代表真实ADL队列排名
     */
    private Integer adlRiskLevel;
    
    /**
     * 创建时间（时间戳）
     */
    private String createTime;
    
    /**
     * 更新时间（时间戳）
     */
    private String updateTime;

    /** 跟单项目 ID；普通合约仓位为空。 */
    private String projectId;

    /** 单据类型：0-带单，1-跟单。 */
    private Integer main;
}

