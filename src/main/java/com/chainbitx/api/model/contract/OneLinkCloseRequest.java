package com.chainbitx.api.model.contract;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 一键全平请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OneLinkCloseRequest {
    
    /**
     * 合约ID（不传则平掉所有合约的持仓）
     */
    private Integer contractId;

    /** 跟单项目 ID；不传时只平普通合约仓位。 */
    private Long projectId;
}

