package com.chainbitx.api.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * ChainBitX API 配置类
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = {"apiKey", "secretKey"})
public class ApiConfig {

    public static final String DEFAULT_BASE_URL = "https://www.chainbitx.com";
    
    /**
     * API 基础 URL
     */
    @Builder.Default
    private String baseUrl = DEFAULT_BASE_URL;
    
    /**
     * API Key
     */
    private String apiKey;
    
    /**
     * API Secret
     */
    private String secretKey;
    
    /**
     * 连接超时时间（毫秒）
     */
    @Builder.Default
    private int connectTimeout = 30000;
    
    /**
     * 读取超时时间（毫秒）
     */
    @Builder.Default
    private int readTimeout = 30000;
}

