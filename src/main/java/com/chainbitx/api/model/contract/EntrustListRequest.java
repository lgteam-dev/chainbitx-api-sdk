package com.chainbitx.api.model.contract;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** 委托记录分页查询条件。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EntrustListRequest {
    @Builder.Default
    private Integer page = 1;
    @Builder.Default
    private Integer size = 10;
    private String contractId;
    private Integer direction;
    private String tradeType;
    private String startTime;
    private String endTime;
    private List<Integer> directions;
    private Integer entrustType;
    /** 跟单项目 ID；不传表示普通合约账户。 */
    private Long projectId;
}
