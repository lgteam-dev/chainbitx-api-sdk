package com.chainbitx.api.model.following;

import lombok.Data;

import java.math.BigDecimal;

/** 当前跟单项目信息。 */
@Data
public class FollowingProjectInfo {
    private Long projectId;
    private String projectIdStr;
    private Long ownerUserId;
    private String ownerUserIdStr;
    private String avatar;
    private String projectName;
    private String bgColor;
    private Long startTime;
    private BigDecimal floatingPln;
    private BigDecimal pln;
    private Integer status;
    private Integer qtyMode;
    private Integer direction;
    private BigDecimal balanceQtyMode1;
    private Double marginLeverQtyMode2;
    private BigDecimal fixedQtyMode3;
    private Long userCopyId;
    private String copyUserIdStr;
}
