package com.chainbitx.api.model.ws;

/**
 * 支持的合约 K 线周期。
 */
public enum KlinePeriod {
    ONE_MINUTE("1MIN"),
    FIVE_MINUTES("5MIN"),
    FIFTEEN_MINUTES("15MIN"),
    THIRTY_MINUTES("30MIN"),
    ONE_HOUR("60MIN"),
    ONE_DAY("1DAY"),
    ONE_WEEK("1WEEK"),
    ONE_MONTH("1MONTH"),
    ONE_YEAR("1YEAR");

    private final String code;

    KlinePeriod(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
