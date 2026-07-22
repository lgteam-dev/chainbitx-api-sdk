package com.chainbitx.api.model.contract;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 查询请求（用于查询委托和仓位）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryRequest {
    
    /**
     * 合约名称（如：BTC/USDT），不传则查询所有合约
     */
    private String coinsName;
}

