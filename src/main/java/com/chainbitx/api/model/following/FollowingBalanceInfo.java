package com.chainbitx.api.model.following;

import lombok.Data;

import java.math.BigDecimal;

/** 跟单项目钱包余额。 */
@Data
public class FollowingBalanceInfo {
    private Long id;
    private Long userId;
    private Long projectId;
    private Long coinId;
    private String coinName;
    private BigDecimal balance;
    private BigDecimal freeze;
    private BigDecimal pln;
    private Long createTime;
    private Long updateTime;
}
