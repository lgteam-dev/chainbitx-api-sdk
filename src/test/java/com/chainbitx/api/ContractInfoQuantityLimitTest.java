package com.chainbitx.api;

import com.alibaba.fastjson2.JSON;
import com.chainbitx.api.model.market.ContractInfo;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ContractInfoQuantityLimitTest {
    @Test
    void readsNewCoinBoundsAndRetainsLegacyAmounts() {
        ContractInfo info = JSON.parseObject("""
                {"coinNumMin":"0.001","coinNumMax":"0.01","numMin":"100","numMax":"10000"}
                """, ContractInfo.class);
        assertEquals("0.001", info.getCoinNumMin());
        assertEquals("0.01", info.getCoinNumMax());
        assertEquals("100", info.getNumMin());
        assertEquals("10000", info.getNumMax());
        assertNull(JSON.parseObject("{}", ContractInfo.class).getCoinNumMax());
    }
}
