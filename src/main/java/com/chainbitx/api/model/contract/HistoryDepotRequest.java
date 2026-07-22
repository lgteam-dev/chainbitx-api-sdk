package com.chainbitx.api.model.contract;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** 历史仓位分页查询条件。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HistoryDepotRequest {
    private Integer depotType;
    private Long contractId;
    private String startTime;
    private String endTime;
    @Builder.Default
    private Integer page = 1;
    @Builder.Default
    private Integer rows = 10;
    /** 跟单项目 ID；不传表示普通合约账户。 */
    private Long projectId;
}
