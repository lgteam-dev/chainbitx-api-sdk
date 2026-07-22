package com.chainbitx.api.model.contract;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 一键撤单请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllCancellationsRequest {
    
    /**
     * 合约ID（可选，不传则撤销所有合约的委托）
     */
    private String contractId;
    
    /**
     * 仓位类型
     */
    private Integer depotType;

    /** 跟单项目 ID；不传时只撤销普通合约委托。 */
    private Long projectId;
}

