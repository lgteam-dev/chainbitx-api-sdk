package com.chainbitx.api.util;

import cn.hutool.crypto.SecureUtil;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * ChainBitX API 签名工具类
 */
public class SignUtil {

    private static final String HMAC_SHA_256 = "HmacSHA256";

    private SignUtil() {
    }

    /**
     * 创建 ChainBitX API 签名。
     *
     * @param timestamp  ISO 8601 UTC 时间戳
     * @param method     HTTP 方法
     * @param requestPath 原始请求路径，GET 请求包含原始查询串
     * @param body       实际发送的原始请求体；无请求体时传空字符串
     * @param secretKey  API Secret
     */
    public static String createSign(String timestamp, String method, String requestPath,
                                    String body, String secretKey) {
        String prehash = timestamp
                + method.toUpperCase(Locale.ROOT)
                + requestPath
                + (body == null ? "" : body);
        try {
            Mac mac = Mac.getInstance(HMAC_SHA_256);
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), HMAC_SHA_256));
            byte[] digest = mac.doFinal(prehash.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is unavailable", e);
        }
    }

    /**
     * 生成旧版 API 签名。仅为兼容直接调用该工具方法的旧代码保留。
     *
     * @param params    请求参数（不包含sign）
     * @param secretKey API 密钥
     * @param timestamp 时间戳
     * @param nonce     随机数
     * @return SHA256签名字符串
     */
    @Deprecated
    public static String createSign(Map<String, String> params, String secretKey, String timestamp, String nonce) {
        // 1. 获取所有key并排序（忽略sign字段）
        List<String> keys = new ArrayList<>(params.keySet());
        Collections.sort(keys);

        // 2. 按照 key=value& 格式拼接
        StringBuilder sb = new StringBuilder();
        for (String key : keys) {
            if ("x-api-sign".equalsIgnoreCase(key)) {
                continue;
            }
            sb.append(key).append("=").append(params.get(key)).append("&");
        }

        // 3. 追加 nonce、secret、timestamp
        sb.append("nonce=").append(nonce).append("&");
        sb.append("secret=").append(secretKey).append("&");
        sb.append("timestamp=").append(timestamp);

        // 4. SHA256哈希。不得记录待签名字符串，其中包含 API Secret。
        return SecureUtil.sha256(sb.toString());
    }

    /**
     * 将JSON对象递归展开为扁平化的Map
     * 示例：{"order": {"id": 1}} => order.id=1
     */
    public static void flattenJson(Object obj, String prefix, Map<String, String> result) {
        if (obj instanceof Map) {
            Map<?, ?> map = (Map<?, ?>) obj;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String newPrefix = prefix.isEmpty() ? entry.getKey().toString() : prefix + "." + entry.getKey();
                flattenJson(entry.getValue(), newPrefix, result);
            }
        } else if (obj instanceof List) {
            List<?> list = (List<?>) obj;
            for (int i = 0; i < list.size(); i++) {
                String newPrefix = prefix + "[" + i + "]";
                flattenJson(list.get(i), newPrefix, result);
            }
        } else if (obj != null) {
            result.put(prefix, obj.toString());
        }
    }

    /**
     * 生成随机nonce字符串
     */
    public static String generateNonce() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}

