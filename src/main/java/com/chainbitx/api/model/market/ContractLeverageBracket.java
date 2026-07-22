package com.chainbitx.api.model.market;

import lombok.Data;

/** 合约杠杆与维持保证金率档位。 */
@Data
public class ContractLeverageBracket {
    private String contractId;
    private Integer maxLeverage;
    private String notionalValueMin;
    private String notionalValueMax;
    private String maintenanceMarginRate;
}
