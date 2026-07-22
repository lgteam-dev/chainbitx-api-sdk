package com.chainbitx.api.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class SignUtilTest {

    @Test
    void createsExpectedHmacSignature() {
        String actual = SignUtil.createSign(
                "2020-12-08T09:08:57.715Z",
                "GET",
                "/api/v5/account/balance?ccy=BTC",
                "",
                "22582BD0CFF14C41EDBF1AB98506286D");

        assertEquals("HiZhvSfMtWJA3uUIVXV3a/bSXNPCWvYFXoGCVS8V4zY=", actual);
    }

    @Test
    @SuppressWarnings("deprecation")
    void createsSignatureWithSortedParameters() throws Exception {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("z", "last");
        params.put("a", "first");

        String actual = SignUtil.createSign(params, "secret", "123", "nonce");
        String canonical = "a=first&z=last&nonce=nonce&secret=secret&timestamp=123";

        assertEquals(sha256(canonical), actual);
    }

    @Test
    void flattensNestedObjectsAndArrays() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("id", 7);
        order.put("items", List.of(Map.of("symbol", "BTC-USDT")));
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("order", order);
        input.put("ignored", null);

        Map<String, String> actual = new LinkedHashMap<>();
        SignUtil.flattenJson(input, "", actual);

        assertEquals("7", actual.get("order.id"));
        assertEquals("BTC-USDT", actual.get("order.items[0].symbol"));
        assertFalse(actual.containsKey("ignored"));
    }

    private static String sha256(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder result = new StringBuilder(digest.length * 2);
        for (byte item : digest) {
            result.append(String.format("%02x", item));
        }
        return result.toString();
    }
}
