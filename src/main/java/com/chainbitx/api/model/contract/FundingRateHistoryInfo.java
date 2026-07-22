package com.chainbitx.api.model.contract;

import lombok.Data;

/** 历史资金费率记录。 */
@Data
public class FundingRateHistoryInfo {
    private String settlementRate;
    private String symbol;
    private String contractId;
    private String settlementTime;
}
