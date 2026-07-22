package com.chainbitx.api.model.contract;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 取消委托请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CancelEntrustRequest {
    
    /**
     * 委托ID
     */
    private String entrustId;

    /** 跟单项目 ID；跟单委托撤销时必传。 */
    private Long projectId;
}

