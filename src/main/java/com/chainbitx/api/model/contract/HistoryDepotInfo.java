package com.chainbitx.api.model.contract;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/** 历史仓位信息。 */
@Data
public class HistoryDepotInfo {
    private String coinsName;
    private Integer closeDepotType;
    private Integer direction;
    private String createTime;
    private String endTime;
    private Integer depotType;
    private Integer multiple;
    private BigDecimal finishedHoldAmount;
    private BigDecimal holdAmount;
    private BigDecimal openDepotPrice;
    private Integer depotMode;
    private BigDecimal finishedProfitLoss;
    private BigDecimal unfinishedProfitLoss;
    private BigDecimal closeDepotPrice;
    private BigDecimal motherHoldAmount;
    private BigDecimal motherFinishedHoldAmount;
    private BigDecimal childCoinAmount;
    private String childCoinName;
    private String motherCoinName;
    private List<DepotTakeLossInfo> depotTakeLossList;
    private Integer takeLossNum;
    private String returnRate;
    private String projectId;
    private Integer main;
}
