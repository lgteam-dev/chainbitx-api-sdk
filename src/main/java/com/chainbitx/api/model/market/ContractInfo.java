package com.chainbitx.api.model.market;

import lombok.Data;

/**
 * 合约信息
 */
@Data
public class ContractInfo {
    
    /**
     * 合约ID
     */
    private String id;
    
    /**
     * 币种ID
     */
    private String coinsId;
    
    /**
     * 合约名称
     */
    private String coinsName;
    
    /**
     * 合约图标URL
     */
    private String icon;
    
    /**
     * 子币ID
     */
    private String childCoinId;
    
    /**
     * 母币ID
     */
    private String motherCoinId;
    
    /**
     * 合约类型
     */
    private Integer type;
    
    /**
     * 合约状态
     */
    private Integer status;
    
    /**
     * 是否开放：0-开放，1-关闭
     */
    private Integer isOpen;
    
    /**
     * 是否热门：0-否，1-是
     */
    private Integer isHot;
    
    /**
     * 排序序号
     */
    private Integer sort;
    
    /**
     * 合约单位
     */
    private String unit;
    
    /**
     * 旧最大委托金额（USDT，已停用）
     */
    private String numMax;
    
    /**
     * 旧最小委托金额（USDT，已停用）
     */
    private String numMin;

    /** 最小下单基础币数量；null 表示不限制。 */
    private String coinNumMin;

    /** 最大下单基础币数量；null 表示不限制。 */
    private String coinNumMax;
    
    /**
     * 支持的杠杆倍数
     */
    private String multiples;
    
    /**
     * 最大持仓数量
     */
    private Integer holdDepotNum;
    
    /**
     * 开仓手续费率
     */
    private String openCommissionChargeRate;
    
    /**
     * 平仓手续费率
     */
    private String closeCommissionChargeRate;
    
    /**
     * 点差率
     */
    private String pointDifferenceRate;
    
    /**
     * 资金费率周期（小时）
     */
    private Integer fundingRatePeriod;

    /**
     * 行情聚合所需数据源数量
     */
    private Integer aggregationSourceCount;
    
    /**
     * 价格精度（小数位数）
     */
    private Integer pricePrecision;
    
    /**
     * 数量精度（小数位数）
     */
    private Integer amountPrecision;
    
    /**
     * 深度档位间隔
     */
    private String depthInterval;
    
    /**
     * 创建时间
     */
    private String createTime;
    
    /**
     * 开始时间
     */
    private String startTime;
    
    /**
     * 结束时间（null表示永续）
     */
    private String endTime;
    
    /**
     * 结算时间
     */
    private String settleTime;
}

