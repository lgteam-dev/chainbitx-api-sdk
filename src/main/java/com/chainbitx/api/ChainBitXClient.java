package com.chainbitx.api;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import com.chainbitx.api.config.ApiConfig;
import com.chainbitx.api.exception.ChainBitXApiException;
import com.chainbitx.api.model.PageResult;
import com.chainbitx.api.model.Result;
import com.chainbitx.api.model.contract.AllCancellationsRequest;
import com.chainbitx.api.model.contract.CancelEntrustRequest;
import com.chainbitx.api.model.contract.DepotInfo;
import com.chainbitx.api.model.contract.EntrustInfo;
import com.chainbitx.api.model.contract.EntrustListRequest;
import com.chainbitx.api.model.contract.EntrustRequest;
import com.chainbitx.api.model.contract.FundingRateHistoryInfo;
import com.chainbitx.api.model.contract.HistoryDepotInfo;
import com.chainbitx.api.model.contract.HistoryDepotRequest;
import com.chainbitx.api.model.contract.LimitCloseRequest;
import com.chainbitx.api.model.contract.MarketCloseRequest;
import com.chainbitx.api.model.contract.OneLinkCloseRequest;
import com.chainbitx.api.model.following.FollowingBalanceInfo;
import com.chainbitx.api.model.following.FollowingProjectInfo;
import com.chainbitx.api.model.market.ContractInfo;
import com.chainbitx.api.model.market.ContractLeverageBracket;
import com.chainbitx.api.util.SignUtil;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * ChainBitX REST API 客户端。
 * <p>
 * 实例是不可变且可复用的；私有请求使用 HMAC-SHA256 签名。
 */
public class ChainBitXClient {

    private static final String MARKET_CONTRACT_LIST = "/bsex-market/api/contract/list";
    private static final String MARKET_CONTRACT_PRICE = "/bsex-market/api/contract/price";
    private static final String MARKET_LEVERAGE_BRACKET = "/bsex-market/contract/leverage-bracket";
    private static final String CONTRACT_API = "/bsex-contract-new/api";
    private static final String FUNDING_RATE_HISTORY = "/bsex-contract-new/contractFundFee/history";
    private static final String FOLLOWING_API = "/bsex-following/api/following";

    private final ApiConfig config;

    public ChainBitXClient(ApiConfig config) {
        Objects.requireNonNull(config, "config must not be null");
        if (isBlank(config.getBaseUrl())) {
            throw new IllegalArgumentException("baseUrl must not be blank");
        }
        if (config.getConnectTimeout() <= 0 || config.getReadTimeout() <= 0) {
            throw new IllegalArgumentException("timeouts must be greater than 0");
        }

        this.config = ApiConfig.builder()
                .baseUrl(stripTrailingSlash(config.getBaseUrl().trim()))
                .apiKey(config.getApiKey())
                .secretKey(config.getSecretKey())
                .connectTimeout(config.getConnectTimeout())
                .readTimeout(config.getReadTimeout())
                .build();
    }

    /**
     * 获取平台支持的合约列表（公开接口）。
     */
    public Result<List<ContractInfo>> getContractList() {
        return getContractList(false);
    }

    /**
     * 获取平台支持的合约列表。
     *
     * @param withSign 是否携带 API 签名
     */
    public Result<List<ContractInfo>> getContractList(boolean withSign) {
        String url = url(MARKET_CONTRACT_LIST);
        TypeReference<Result<List<ContractInfo>>> type = new TypeReference<>() { };
        if (withSign) {
            return getWithSign(MARKET_CONTRACT_LIST, Collections.emptyMap(), type);
        }
        return execute(configure(HttpRequest.get(url)), type);
    }

    /**
     * 查询指定合约或全部合约的最新成交价格（公开接口）。
     *
     * @param symbol 交易对，例如 BTC-USDT；传 null 或空字符串查询全部
     */
    public Map<String, String> getContractPrice(String symbol) {
        return getContractPrice(symbol, false);
    }

    /**
     * 查询指定合约或全部合约的最新成交价格。
     */
    public Map<String, String> getContractPrice(String symbol, boolean withSign) {
        String url = url(MARKET_CONTRACT_PRICE);
        Map<String, String> params = new LinkedHashMap<>();
        if (!isBlank(symbol)) {
            params.put("symbol", symbol.trim());
        }

        TypeReference<Map<String, String>> type = new TypeReference<>() { };
        if (withSign) {
            return getWithSign(MARKET_CONTRACT_PRICE, params, type);
        }

        HttpRequest request = configure(HttpRequest.get(url));
        params.forEach(request::form);
        return execute(request, type);
    }

    /** 查询合约杠杆和维持保证金率档位。 */
    public Result<List<ContractLeverageBracket>> getContractLeverageBrackets(String symbol) {
        return getContractLeverageBrackets(symbol, true);
    }

    /**
     * 查询合约杠杆和维持保证金率档位。
     *
     * @param symbol   交易对，例如 BTC-USDT
     * @param withSign 是否携带 API 签名
     */
    public Result<List<ContractLeverageBracket>> getContractLeverageBrackets(String symbol, boolean withSign) {
        if (isBlank(symbol)) {
            throw new IllegalArgumentException("symbol must not be blank");
        }
        String url = url(MARKET_LEVERAGE_BRACKET);
        Map<String, String> params = new LinkedHashMap<>();
        params.put("symbol", symbol.trim());
        TypeReference<Result<List<ContractLeverageBracket>>> type = new TypeReference<>() { };
        if (withSign) {
            return getWithSign(MARKET_LEVERAGE_BRACKET, params, type);
        }
        HttpRequest request = configure(HttpRequest.get(url));
        params.forEach(request::form);
        return execute(request, type);
    }

    /** 分页查询历史资金费率。 */
    public Result<PageResult<FundingRateHistoryInfo>> getFundingRateHistory(
            String symbol, int page, int size) {
        return getFundingRateHistory(symbol, page, size, true);
    }

    /**
     * 分页查询历史资金费率。
     *
     * @param symbol   交易对，例如 BTC-USDT
     * @param page     页码，从 1 开始
     * @param size     每页条数
     * @param withSign 是否携带 API 签名
     */
    public Result<PageResult<FundingRateHistoryInfo>> getFundingRateHistory(
            String symbol, int page, int size, boolean withSign) {
        if (isBlank(symbol)) {
            throw new IllegalArgumentException("symbol must not be blank");
        }
        if (page <= 0 || size <= 0) {
            throw new IllegalArgumentException("page and size must be greater than 0");
        }
        String url = url(FUNDING_RATE_HISTORY);
        Map<String, String> params = new LinkedHashMap<>();
        params.put("symbol", symbol.trim());
        params.put("page", String.valueOf(page));
        params.put("size", String.valueOf(size));
        TypeReference<Result<PageResult<FundingRateHistoryInfo>>> type = new TypeReference<>() { };
        if (withSign) {
            return getWithSign(FUNDING_RATE_HISTORY, params, type);
        }
        HttpRequest request = configure(HttpRequest.get(url));
        params.forEach(request::form);
        return execute(request, type);
    }

    /** 委托下单。 */
    public Result<Object> createEntrust(EntrustRequest request) {
        return postWithSign(CONTRACT_API + "/entrust/add", requireRequest(request), resultObjectType());
    }

    /**
     * 分页查询委托记录。
     */
    public Result<PageResult<EntrustInfo>> getEntrustList(EntrustListRequest request) {
        return postWithSign(CONTRACT_API + "/entrust/list", requireRequest(request),
                new TypeReference<>() { });
    }

    /** 查询当前委托；coinsName 示例：BTC/USDT。 */
    public Result<List<EntrustInfo>> getCurrentEntrust(String coinsName) {
        return getCurrentEntrust(coinsName, null);
    }

    /** 查询指定跟单项目的当前委托；projectId 为空时查询普通合约委托。 */
    public Result<List<EntrustInfo>> getCurrentEntrust(String coinsName, Long projectId) {
        return postWithSign(CONTRACT_API + "/entrust/pushList", queryBody(coinsName, projectId),
                new TypeReference<>() { });
    }

    /** 查询当前仓位；coinsName 示例：BTC/USDT。 */
    public Result<List<DepotInfo>> getCurrentDepot(String coinsName) {
        return getCurrentDepot(coinsName, null);
    }

    /** 查询指定跟单项目的当前仓位；projectId 为空时查询普通合约仓位。 */
    public Result<List<DepotInfo>> getCurrentDepot(String coinsName, Long projectId) {
        return postWithSign(CONTRACT_API + "/depot/pushList", queryBody(coinsName, projectId),
                new TypeReference<>() { });
    }

    /**
     * 分页查询历史仓位。
     */
    public Result<PageResult<HistoryDepotInfo>> getHistoryDepots(HistoryDepotRequest request) {
        return postWithSign(CONTRACT_API + "/depot/historyDepot", requireRequest(request),
                new TypeReference<>() { });
    }

    /** 市价平仓。 */
    public Result<Object> marketClose(MarketCloseRequest request) {
        return postWithSign(CONTRACT_API + "/depot/marketClose", requireRequest(request), resultObjectType());
    }

    /** 限价平仓。 */
    public Result<Object> limitClose(LimitCloseRequest request) {
        return postWithSign(CONTRACT_API + "/depot/limitClose", requireRequest(request), resultObjectType());
    }

    /** 一键全平。 */
    public Result<Object> oneLinkClose(OneLinkCloseRequest request) {
        return postWithSign(CONTRACT_API + "/depot/onlinkClose", requireRequest(request), resultObjectType());
    }

    /** 取消单个委托。 */
    public Result<Object> cancelEntrust(CancelEntrustRequest request) {
        return postWithSign(CONTRACT_API + "/entrust/cancel", requireRequest(request), resultObjectType());
    }

    /** 一键撤单。 */
    public Result<Object> allCancellations(AllCancellationsRequest request) {
        return postWithSign(CONTRACT_API + "/entrust/allCancellations", requireRequest(request), resultObjectType());
    }

    /** 查询当前用户正在跟随的项目。 */
    public Result<List<FollowingProjectInfo>> getCurrentFollowingProjects() {
        return postWithSign(FOLLOWING_API + "/project-list", Collections.emptyMap(),
                new TypeReference<>() { });
    }

    /** 查询当前用户指定跟单项目的详情。 */
    public Result<FollowingProjectInfo> getCurrentFollowingProject(Long projectId) {
        return postWithSign(FOLLOWING_API + "/project-detail", projectBody(projectId),
                new TypeReference<>() { });
    }

    /** 查询当前用户指定跟单项目的钱包余额。 */
    public Result<FollowingBalanceInfo> getFollowingBalance(Long projectId) {
        return postWithSign(FOLLOWING_API + "/balance", projectBody(projectId),
                new TypeReference<>() { });
    }

    private <T> T postWithSign(String path, Object body, TypeReference<T> resultType) {
        requireCredentials();
        String timestamp = isoTimestamp();
        String jsonBody = JSON.toJSONString(body);
        String sign = SignUtil.createSign(timestamp, "POST", path, jsonBody, config.getSecretKey());

        HttpRequest request = configure(HttpRequest.post(url(path)))
                .header("Content-Type", "application/json")
                .body(jsonBody);
        addSignatureHeaders(request, timestamp, sign);
        return execute(request, resultType);
    }

    private <T> T getWithSign(String path, Map<String, String> params, TypeReference<T> resultType) {
        requireCredentials();
        String requestPath = appendQuery(path, params);
        String timestamp = isoTimestamp();
        String sign = SignUtil.createSign(timestamp, "GET", requestPath, "", config.getSecretKey());

        HttpRequest request = configure(HttpRequest.get(url(requestPath)));
        addSignatureHeaders(request, timestamp, sign);
        return execute(request, resultType);
    }

    private void addSignatureHeaders(HttpRequest request, String timestamp, String sign) {
        request.header("OK-ACCESS-KEY", config.getApiKey())
                .header("OK-ACCESS-TIMESTAMP", timestamp)
                .header("OK-ACCESS-SIGN", sign);
    }

    private HttpRequest configure(HttpRequest request) {
        return request.setConnectionTimeout(config.getConnectTimeout())
                .setReadTimeout(config.getReadTimeout());
    }

    private <T> T execute(HttpRequest request, TypeReference<T> resultType) {
        try (HttpResponse response = request.execute()) {
            int status = response.getStatus();
            if (status < 200 || status >= 300) {
                throw new ChainBitXApiException("ChainBitX API returned HTTP " + status,
                        status, response.body());
            }
            try {
                return JSON.parseObject(response.body(), resultType);
            } catch (RuntimeException exception) {
                throw new ChainBitXApiException("Unable to parse ChainBitX API response", status, exception);
            }
        } catch (ChainBitXApiException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new ChainBitXApiException("ChainBitX API request failed", exception);
        }
    }

    private void requireCredentials() {
        if (isBlank(config.getApiKey()) || isBlank(config.getSecretKey())) {
            throw new IllegalStateException("apiKey and secretKey are required for signed requests");
        }
    }

    private String url(String path) {
        return config.getBaseUrl() + path;
    }

    private static Map<String, Object> queryBody(String coinsName, Long projectId) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (!isBlank(coinsName)) {
            body.put("coinsName", coinsName.trim());
        }
        if (projectId != null) {
            body.put("projectId", projectId);
        }
        return body;
    }

    private static Map<String, Object> projectBody(Long projectId) {
        if (projectId == null) {
            throw new IllegalArgumentException("projectId must not be null");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("projectId", projectId);
        return body;
    }

    private static <T> T requireRequest(T request) {
        return Objects.requireNonNull(request, "request must not be null");
    }

    private static TypeReference<Result<Object>> resultObjectType() {
        return new TypeReference<>() { };
    }

    private static String isoTimestamp() {
        return Instant.now().toString();
    }

    private static String appendQuery(String path, Map<String, String> params) {
        if (params.isEmpty()) {
            return path;
        }
        StringBuilder result = new StringBuilder(path).append('?');
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (result.charAt(result.length() - 1) != '?') {
                result.append('&');
            }
            result.append(encodeQueryComponent(entry.getKey()))
                    .append('=')
                    .append(encodeQueryComponent(entry.getValue()));
        }
        return result.toString();
    }

    private static String encodeQueryComponent(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String stripTrailingSlash(String value) {
        int end = value.length();
        while (end > 0 && value.charAt(end - 1) == '/') {
            end--;
        }
        return value.substring(0, end);
    }
}
