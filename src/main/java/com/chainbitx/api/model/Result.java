package com.chainbitx.api.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 通用响应结果
 *
 * @param <T> 数据类型
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {
    
    /**
     * 响应状态码，200表示成功
     */
    private Integer code;
    
    /**
     * 响应消息
     */
    private String msg;
    
    /**
     * 响应数据
     */
    private T data;

    public boolean isSuccess() {
        return Integer.valueOf(200).equals(code);
    }

    /**
     * 保留旧版调用方式，建议新代码使用 {@link #isSuccess()}。
     */
    public boolean getSuccess() {
        return isSuccess();
    }
}

