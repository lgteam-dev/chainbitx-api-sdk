package com.chainbitx.api;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.chainbitx.api.config.ApiConfig;
import com.chainbitx.api.exception.ChainBitXApiException;
import com.chainbitx.api.model.Result;
import com.chainbitx.api.model.contract.AllCancellationsRequest;
import com.chainbitx.api.model.contract.CancelEntrustRequest;
import com.chainbitx.api.model.contract.EntrustInfo;
import com.chainbitx.api.model.contract.EntrustListRequest;
import com.chainbitx.api.model.contract.EntrustRequest;
import com.chainbitx.api.model.contract.FundingRateHistoryInfo;
import com.chainbitx.api.model.contract.HistoryDepotRequest;
import com.chainbitx.api.model.contract.LimitCloseRequest;
import com.chainbitx.api.model.contract.MarketCloseRequest;
import com.chainbitx.api.model.contract.OneLinkCloseRequest;
import com.chainbitx.api.model.PageResult;
import com.chainbitx.api.model.following.FollowingBalanceInfo;
import com.chainbitx.api.model.following.FollowingProjectInfo;
import com.chainbitx.api.model.market.ContractLeverageBracket;
import com.chainbitx.api.util.SignUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChainBitXClientTest {

    private HttpServer server;
    private String baseUrl;

    @Test
    void doesNotExposeCredentialsInConfigString() {
        ApiConfig config = ApiConfig.builder()
                .apiKey("visible-api-key")
                .secretKey("visible-api-secret")
                .build();

        assertFalse(config.toString().contains("visible-api-key"));
        assertFalse(config.toString().contains("visible-api-secret"));
    }

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void queriesPublicContractPrice() {
        server.createContext("/bsex-market/api/contract/price", exchange -> {
            assertEquals("symbol=BTC-USDT", exchange.getRequestURI().getQuery());
            respond(exchange, 200, "{\"BTC/USDT\":\"65000.12\"}");
        });

        ChainBitXClient client = new ChainBitXClient(ApiConfig.builder()
                .baseUrl(baseUrl + "/")
                .build());

        Map<String, String> prices = client.getContractPrice("BTC-USDT");
        assertEquals("65000.12", prices.get("BTC/USDT"));
    }

    @Test
    void signsPrivatePostRequest() {
        AtomicReference<String> bodyRef = new AtomicReference<>();
        AtomicReference<Map<String, String>> headersRef = new AtomicReference<>();
        server.createContext("/bsex-contract-new/api/entrust/add", exchange -> {
            bodyRef.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            Map<String, String> headers = new LinkedHashMap<>();
            headers.put("apiKey", exchange.getRequestHeaders().getFirst("OK-ACCESS-KEY"));
            headers.put("timestamp", exchange.getRequestHeaders().getFirst("OK-ACCESS-TIMESTAMP"));
            headers.put("sign", exchange.getRequestHeaders().getFirst("OK-ACCESS-SIGN"));
            headers.put("passphrase", exchange.getRequestHeaders().getFirst("OK-ACCESS-PASSPHRASE"));
            headers.put("nonce", exchange.getRequestHeaders().getFirst("x-api-nonce"));
            headersRef.set(headers);
            respond(exchange, 200, "{\"code\":200,\"msg\":\"success\",\"data\":null}");
        });

        ChainBitXClient client = authenticatedClient();
        Result<Object> result = client.createEntrust(EntrustRequest.builder()
                .contractId(1L)
                .direction(0)
                .tradeType(1)
                .entrustAmount(new BigDecimal("0.01"))
                .multiple(10)
                .denominatedUnit(1)
                .depotType(0)
                .depotMode(0)
                .entrustType(0)
                .build());

        assertTrue(result.isSuccess());
        assertNotNull(bodyRef.get());
        assertEquals("test-api-key", headersRef.get().get("apiKey"));
        assertNotNull(Instant.parse(headersRef.get().get("timestamp")));
        assertNull(headersRef.get().get("passphrase"));
        assertNull(headersRef.get().get("nonce"));

        String expected = SignUtil.createSign(
                headersRef.get().get("timestamp"),
                "POST",
                "/bsex-contract-new/api/entrust/add",
                bodyRef.get(),
                "test-secret");
        assertEquals(expected, headersRef.get().get("sign"));
    }

    @Test
    void signsExactGetPathAndEncodedQuery() {
        AtomicReference<String> timestampRef = new AtomicReference<>();
        AtomicReference<String> signRef = new AtomicReference<>();
        server.createContext("/bsex-market/api/contract/price", exchange -> {
            assertEquals("symbol=BTC%20USDT", exchange.getRequestURI().getRawQuery());
            timestampRef.set(exchange.getRequestHeaders().getFirst("OK-ACCESS-TIMESTAMP"));
            signRef.set(exchange.getRequestHeaders().getFirst("OK-ACCESS-SIGN"));
            respond(exchange, 200, "{\"BTC/USDT\":\"65000.12\"}");
        });

        Map<String, String> result = authenticatedClient().getContractPrice("BTC USDT", true);

        assertEquals("65000.12", result.get("BTC/USDT"));
        String expected = SignUtil.createSign(
                timestampRef.get(),
                "GET",
                "/bsex-market/api/contract/price?symbol=BTC%20USDT",
                "",
                "test-secret");
        assertEquals(expected, signRef.get());
    }

    @Test
    void queriesFollowingProjectsAndBalanceWithApiSignature() {
        Map<String, String> bodies = new ConcurrentHashMap<>();
        server.createContext("/bsex-following/api/following/project-list", exchange -> {
            bodies.put(exchange.getRequestURI().getPath(), readBody(exchange));
            assertNotNull(exchange.getRequestHeaders().getFirst("OK-ACCESS-SIGN"));
            respond(exchange, 200, "{\"code\":200,\"msg\":\"success\",\"data\":[{"
                    + "\"projectId\":99,\"projectName\":\"alpha\",\"balanceQtyMode1\":\"120.5\"}]}");
        });
        server.createContext("/bsex-following/api/following/project-detail", exchange -> {
            bodies.put(exchange.getRequestURI().getPath(), readBody(exchange));
            respond(exchange, 200, "{\"code\":200,\"msg\":\"success\",\"data\":{"
                    + "\"projectId\":99,\"projectName\":\"alpha\"}}");
        });
        server.createContext("/bsex-following/api/following/balance", exchange -> {
            bodies.put(exchange.getRequestURI().getPath(), readBody(exchange));
            respond(exchange, 200, "{\"code\":200,\"msg\":\"success\",\"data\":{"
                    + "\"projectId\":99,\"coinName\":\"USDT\",\"balance\":\"120.5\",\"freeze\":\"3.5\"}}");
        });

        ChainBitXClient client = authenticatedClient();
        Result<List<FollowingProjectInfo>> projects = client.getCurrentFollowingProjects();
        Result<FollowingProjectInfo> project = client.getCurrentFollowingProject(99L);
        Result<FollowingBalanceInfo> balance = client.getFollowingBalance(99L);

        assertEquals("alpha", projects.getData().getFirst().getProjectName());
        assertEquals(99L, project.getData().getProjectId());
        assertEquals(new BigDecimal("120.5"), balance.getData().getBalance());
        assertEquals("{}", bodies.get("/bsex-following/api/following/project-list"));
        assertEquals(99L, JSON.parseObject(bodies.get("/bsex-following/api/following/project-detail")).getLong("projectId"));
        assertEquals(99L, JSON.parseObject(bodies.get("/bsex-following/api/following/balance")).getLong("projectId"));
    }

    @Test
    void sendsProjectIdForAllFollowingContractOperations() {
        Map<String, String> bodies = new ConcurrentHashMap<>();
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            bodies.put(path, readBody(exchange));
            String data = switch (path) {
                case "/bsex-contract-new/api/entrust/pushList", "/bsex-contract-new/api/depot/pushList" -> "[]";
                case "/bsex-contract-new/api/entrust/list", "/bsex-contract-new/api/depot/historyDepot" ->
                        "{\"records\":[],\"total\":0,\"size\":10,\"current\":1,\"pages\":0}";
                default -> "null";
            };
            respond(exchange, 200, "{\"code\":200,\"msg\":\"success\",\"data\":" + data + "}");
        });

        ChainBitXClient client = authenticatedClient();
        long projectId = 99L;
        client.createEntrust(EntrustRequest.builder().contractId(1L).direction(0).tradeType(0)
                .entrustPrice(new BigDecimal("60000")).entrustAmount(new BigDecimal("0.01"))
                .multiple(10).denominatedUnit(1).depotType(0).depotMode(0).entrustType(0)
                .projectId(projectId).build());
        client.getEntrustList(EntrustListRequest.builder().projectId(projectId).build());
        client.getCurrentEntrust("BTC/USDT", projectId);
        client.getCurrentDepot("BTC/USDT", projectId);
        client.getHistoryDepots(HistoryDepotRequest.builder().projectId(projectId).build());
        client.marketClose(MarketCloseRequest.builder().type(1).depotId(10L).projectId(projectId).build());
        client.limitClose(LimitCloseRequest.builder().depotId(10L).closeAmount(new BigDecimal("0.01"))
                .closePrice(new BigDecimal("70000")).projectId(projectId).build());
        client.oneLinkClose(OneLinkCloseRequest.builder().contractId(1).projectId(projectId).build());
        client.cancelEntrust(CancelEntrustRequest.builder().entrustId("11").projectId(projectId).build());
        client.allCancellations(AllCancellationsRequest.builder().contractId("1").projectId(projectId).build());

        List<String> paths = List.of(
                "/bsex-contract-new/api/entrust/add",
                "/bsex-contract-new/api/entrust/list",
                "/bsex-contract-new/api/entrust/pushList",
                "/bsex-contract-new/api/depot/pushList",
                "/bsex-contract-new/api/depot/historyDepot",
                "/bsex-contract-new/api/depot/marketClose",
                "/bsex-contract-new/api/depot/limitClose",
                "/bsex-contract-new/api/depot/onlinkClose",
                "/bsex-contract-new/api/entrust/cancel",
                "/bsex-contract-new/api/entrust/allCancellations");
        for (String path : paths) {
            JSONObject body = JSON.parseObject(bodies.get(path));
            assertEquals(projectId, body.getLongValue("projectId"), path);
        }
    }

    @Test
    void rejectsSignedRequestWithoutCredentials() {
        ChainBitXClient client = new ChainBitXClient(ApiConfig.builder().baseUrl(baseUrl).build());

        assertThrows(IllegalStateException.class,
                () -> client.getCurrentDepot(null));
    }

    @Test
    void parsesFieldsAddedToCurrentEntrustResponse() {
        server.createContext("/bsex-contract-new/api/entrust/pushList", exchange -> respond(exchange, 200,
                "{\"code\":200,\"msg\":\"success\",\"data\":[{"
                        + "\"id\":\"123\",\"source\":1,\"sourceName\":\"API\","
                        + "\"canCloseAmount\":\"0.5\",\"moveTakeProfitStopLossPrice\":\"65000.1\"}]}"));

        Result<List<EntrustInfo>> result = authenticatedClient().getCurrentEntrust(null);

        assertEquals(1, result.getData().getFirst().getSource());
        assertEquals("API", result.getData().getFirst().getSourceName());
        assertEquals("0.5", result.getData().getFirst().getCanCloseAmount());
        assertEquals("65000.1", result.getData().getFirst().getMoveTakeProfitStopLossPrice());
    }

    @Test
    void queriesLeverageBrackets() {
        server.createContext("/bsex-market/contract/leverage-bracket", exchange -> respond(exchange, 200,
                "{\"code\":200,\"msg\":\"success\",\"data\":[{"
                        + "\"contractId\":\"1\",\"maxLeverage\":125,"
                        + "\"notionalValueMin\":\"0\",\"notionalValueMax\":\"50000\","
                        + "\"maintenanceMarginRate\":\"0.004\"}]}"));

        Result<List<ContractLeverageBracket>> result = authenticatedClient()
                .getContractLeverageBrackets("BTC-USDT");

        assertEquals(125, result.getData().getFirst().getMaxLeverage());
        assertEquals("50000", result.getData().getFirst().getNotionalValueMax());
    }

    @Test
    void queriesFundingRateHistory() {
        server.createContext("/bsex-contract-new/contractFundFee/history", exchange -> respond(exchange, 200,
                "{\"code\":200,\"msg\":\"success\",\"data\":{"
                        + "\"records\":[{\"settlementRate\":\"0.0001\",\"symbol\":\"BTC-USDT\","
                        + "\"contractId\":\"1\",\"settlementTime\":\"1784246400000\"}],"
                        + "\"total\":1,\"size\":5,\"current\":1,\"pages\":1}}"));

        Result<PageResult<FundingRateHistoryInfo>> result = authenticatedClient()
                .getFundingRateHistory("BTC-USDT", 1, 5);

        assertEquals("0.0001", result.getData().getRecords().getFirst().getSettlementRate());
        assertEquals("1784246400000", result.getData().getRecords().getFirst().getSettlementTime());
    }

    @Test
    void reportsNonSuccessfulHttpStatus() {
        server.createContext("/bsex-market/api/contract/list",
                exchange -> respond(exchange, 503, "temporarily unavailable"));

        ChainBitXApiException exception = assertThrows(ChainBitXApiException.class,
                () -> authenticatedClient().getContractList());
        assertEquals(503, exception.getHttpStatus());
    }

    private ChainBitXClient authenticatedClient() {
        return new ChainBitXClient(ApiConfig.builder()
                .baseUrl(baseUrl)
                .apiKey("test-api-key")
                .secretKey("test-secret")
                .connectTimeout(5_000)
                .readTimeout(5_000)
                .build());
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }
}
