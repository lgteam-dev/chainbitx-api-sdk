package com.chainbitx.api;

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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Explicitly enabled live-environment checks. Credentials are read only from environment variables.
 */
class LiveApiSmokeIT {

    private static final String BTC_SYMBOL = "BTC-USDT";
    private static final String BTC_COINS_NAME = "BTC/USDT";
    private static final String BTC_CONTRACT_ID = "1";
    private static final BigDecimal TEST_NOTIONAL = new BigDecimal("510");
    private static final int MAX_LEVERAGE = 200;

    @Test
    @EnabledIfEnvironmentVariable(named = "CHAINBITX_LIVE_READ", matches = "true")
    void readsEveryMarketEndpoint() {
        ChainBitXClient client = liveClient();

        Result<List<ContractInfo>> contracts = client.getContractList();
        Result<List<ContractInfo>> signedContracts = client.getContractList(true);
        Map<String, String> allPrices = client.getContractPrice(null);
        Map<String, String> btcPrice = client.getContractPrice(BTC_SYMBOL);
        Map<String, String> signedPrice = client.getContractPrice(BTC_SYMBOL, true);
        Result<List<ContractLeverageBracket>> brackets = client.getContractLeverageBrackets(BTC_SYMBOL);
        Result<PageResult<FundingRateHistoryInfo>> fundingRates =
                client.getFundingRateHistory(BTC_SYMBOL, 1, 5);

        assertSuccess(contracts);
        assertSuccess(signedContracts);
        assertSuccess(brackets);
        assertSuccess(fundingRates);
        assertFalse(contracts.getData().isEmpty());
        assertFalse(signedContracts.getData().isEmpty());
        assertFalse(allPrices.isEmpty());
        assertTrue(btcPrice.containsKey(BTC_SYMBOL));
        assertTrue(signedPrice.containsKey(BTC_SYMBOL));
        assertNotNull(brackets.getData());
        assertNotNull(fundingRates.getData());
        assertNotNull(fundingRates.getData().getRecords());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "CHAINBITX_LIVE_READ", matches = "true")
    void readsPrivateAccountData() {
        ChainBitXClient client = liveClient();

        Result<List<DepotInfo>> depots = client.getCurrentDepot(null);
        Result<List<EntrustInfo>> currentOrders = client.getCurrentEntrust(null);
        Result<PageResult<EntrustInfo>> orderHistory = client.getEntrustList(
                EntrustListRequest.builder().page(1).size(5).build());
        Result<PageResult<HistoryDepotInfo>> depotHistory = client.getHistoryDepots(
                historyRequest(null, 5));

        assertSuccess(depots);
        assertSuccess(currentOrders);
        assertSuccess(orderHistory);
        assertSuccess(depotHistory);
        assertNotNull(depots.getData());
        assertNotNull(currentOrders.getData());
        assertNotNull(orderHistory.getData());
        assertNotNull(depotHistory.getData());
        assertNotNull(depotHistory.getData().getRecords());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "CHAINBITX_LIVE_FOLLOWING_READ", matches = "true")
    void readsFollowingAccountData() {
        ChainBitXClient client = liveClient();

        Result<List<FollowingProjectInfo>> projects;
        try {
            projects = client.getCurrentFollowingProjects();
        } catch (ChainBitXApiException exception) {
            throw new AssertionError("Following project query failed: " + exception.getResponseBody(), exception);
        }
        assertSuccess(projects);
        assertNotNull(projects.getData());
        assertFalse(projects.getData().isEmpty(), "Account has no active following project");

        FollowingProjectInfo selected = selectFollowingProject(projects.getData());
        long projectId = selected.getProjectId();
        Result<FollowingProjectInfo> detail = client.getCurrentFollowingProject(projectId);
        Result<FollowingBalanceInfo> balance = client.getFollowingBalance(projectId);
        Result<List<EntrustInfo>> currentOrders = client.getCurrentEntrust(null, projectId);
        Result<List<DepotInfo>> depots = client.getCurrentDepot(null, projectId);
        Result<PageResult<EntrustInfo>> orderHistory = client.getEntrustList(
                EntrustListRequest.builder().page(1).size(5).projectId(projectId).build());
        Result<PageResult<HistoryDepotInfo>> depotHistory = client.getHistoryDepots(
                historyRequest(projectId, 5));

        assertSuccess(detail);
        assertSuccess(balance);
        assertSuccess(currentOrders);
        assertSuccess(depots);
        assertSuccess(orderHistory);
        assertSuccess(depotHistory);
        assertNotNull(detail.getData());
        assertNotNull(balance.getData());
        assertNotNull(currentOrders.getData());
        assertNotNull(depots.getData());
        assertNotNull(orderHistory.getData());
        assertNotNull(depotHistory.getData());
        assertNotNull(depotHistory.getData().getRecords());
        assertTrue(projectId == detail.getData().getProjectId());
        assertTrue(projectId == balance.getData().getProjectId());

        System.out.printf(
                "Following read verified: projects=%d, selectedProjectId=%d, balance=%s, freeze=%s, orders=%d, depots=%d%n",
                projects.getData().size(), projectId, balance.getData().getBalance(),
                balance.getData().getFreeze(), currentOrders.getData().size(), depots.getData().size());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "CHAINBITX_LIVE_FOLLOWING_CONTRACT_READ", matches = "true")
    void readsFollowingContractDataByProjectId() {
        ChainBitXClient client = liveClient();
        long projectId = requiredLongEnv("CHAINBITX_FOLLOWING_PROJECT_ID");

        Result<List<EntrustInfo>> currentOrders = client.getCurrentEntrust(null, projectId);
        Result<List<DepotInfo>> depots = client.getCurrentDepot(null, projectId);
        Result<PageResult<EntrustInfo>> orderHistory = client.getEntrustList(
                EntrustListRequest.builder().page(1).size(5).projectId(projectId).build());
        Result<PageResult<HistoryDepotInfo>> depotHistory = client.getHistoryDepots(
                historyRequest(projectId, 5));

        assertSuccess(currentOrders);
        assertSuccess(depots);
        assertSuccess(orderHistory);
        assertSuccess(depotHistory);
        assertNotNull(currentOrders.getData());
        assertNotNull(depots.getData());
        assertNotNull(orderHistory.getData());
        assertNotNull(orderHistory.getData().getRecords());
        assertNotNull(depotHistory.getData());
        assertNotNull(depotHistory.getData().getRecords());
        assertTrue(currentOrders.getData().stream()
                .allMatch(order -> String.valueOf(projectId).equals(order.getProjectId())));
        assertTrue(depots.getData().stream()
                .allMatch(depot -> String.valueOf(projectId).equals(depot.getProjectId())));

        System.out.printf(
                "Following contract read verified: projectId=%d, orders=%d, depots=%d, orderHistory=%d, depotHistory=%d%n",
                projectId, currentOrders.getData().size(), depots.getData().size(),
                orderHistory.getData().getRecords().size(), depotHistory.getData().getRecords().size());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "CHAINBITX_LIVE_WRITE", matches = "true")
    void exercisesEveryOrdinaryWriteEndpoint() throws InterruptedException {
        runWriteWorkflow(null);
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "CHAINBITX_LIVE_FOLLOWING_WRITE", matches = "true")
    void exercisesEveryFollowingWriteEndpoint() throws InterruptedException {
        runWriteWorkflow(requiredLongEnv("CHAINBITX_FOLLOWING_PROJECT_ID"));
    }

    private static void runWriteWorkflow(Long projectId) throws InterruptedException {
        ChainBitXClient client = liveClient();
        assertScopeIsEmpty(client, projectId);

        try {
            BigDecimal marketPrice = btcPrice(client);
            BigDecimal farBuyPrice = marketPrice.multiply(new BigDecimal("0.60"))
                    .setScale(1, RoundingMode.DOWN);

            Set<String> noOrders = Set.of();
            createOpenOrder(client, 0, 0, farBuyPrice, projectId);
            String singleOrderId = awaitNewOrderId(client, noOrders, farBuyPrice, projectId);
            assertNotNull(singleOrderId, "Created limit order was not visible");
            assertSuccess(client.cancelEntrust(CancelEntrustRequest.builder()
                    .entrustId(singleOrderId).projectId(projectId).build()));
            assertTrue(awaitOrderAbsent(client, singleOrderId, projectId),
                    "Individually cancelled order is still active");

            awaitOrderRateLimit();
            createOpenOrder(client, 0, 0, farBuyPrice, projectId);
            String bulkOrderId = awaitNewOrderId(client, noOrders, farBuyPrice, projectId);
            assertNotNull(bulkOrderId, "Order for bulk cancellation was not visible");
            assertSuccess(client.allCancellations(AllCancellationsRequest.builder()
                    .contractId(BTC_CONTRACT_ID).projectId(projectId).build()));
            assertTrue(awaitOrderAbsent(client, bulkOrderId, projectId),
                    "Bulk-cancelled order is still active");

            awaitOrderRateLimit();
            DepotInfo marketCloseDepot = openMarketPosition(client, projectId);
            assertSuccess(client.marketClose(MarketCloseRequest.builder()
                    .type(1).depotId(Long.valueOf(marketCloseDepot.getId())).projectId(projectId).build()));
            assertTrue(awaitDepotAbsent(client, marketCloseDepot.getId(), projectId),
                    "Market-closed position is still active");

            awaitOrderRateLimit();
            DepotInfo limitCloseDepot = openMarketPosition(client, projectId);
            BigDecimal farClosePrice = btcPrice(client).multiply(new BigDecimal("1.40"))
                    .setScale(1, RoundingMode.UP);
            assertSuccess(client.limitClose(LimitCloseRequest.builder()
                    .depotId(Long.valueOf(limitCloseDepot.getId()))
                    .closeAmount(new BigDecimal(limitCloseDepot.getUnfinishedHoldAmount()))
                    .closePrice(farClosePrice)
                    .projectId(projectId)
                    .build()));
            String closeOrderId = awaitNewOrderId(client, noOrders, farClosePrice, projectId);
            assertNotNull(closeOrderId, "Limit-close order was not visible");
            assertSuccess(client.cancelEntrust(CancelEntrustRequest.builder()
                    .entrustId(closeOrderId).projectId(projectId).build()));
            assertTrue(awaitOrderAbsent(client, closeOrderId, projectId),
                    "Cancelled limit-close order is still active");
            assertSuccess(client.marketClose(MarketCloseRequest.builder()
                    .type(1).depotId(Long.valueOf(limitCloseDepot.getId())).projectId(projectId).build()));
            assertTrue(awaitDepotAbsent(client, limitCloseDepot.getId(), projectId),
                    "Position used by limit-close test is still active");

            awaitOrderRateLimit();
            DepotInfo oneClickDepot = openMarketPosition(client, projectId);
            assertSuccess(client.oneLinkClose(OneLinkCloseRequest.builder()
                    .contractId(Integer.valueOf(BTC_CONTRACT_ID)).projectId(projectId).build()));
            assertTrue(awaitDepotAbsent(client, oneClickDepot.getId(), projectId),
                    "One-click-closed position is still active");

            Result<PageResult<EntrustInfo>> orderHistory = client.getEntrustList(
                    EntrustListRequest.builder().page(1).size(20).projectId(projectId).build());
            Result<PageResult<HistoryDepotInfo>> depotHistory = client.getHistoryDepots(
                    historyRequest(projectId, 20));
            assertSuccess(orderHistory);
            assertSuccess(depotHistory);
            assertNotNull(orderHistory.getData().getRecords());
            assertNotNull(depotHistory.getData().getRecords());
            assertFalse(depotHistory.getData().getRecords().isEmpty());
            assertScopeIsEmpty(client, projectId);

            System.out.printf("All write endpoints verified: scope=%s, orderHistory=%d, depotHistory=%d%n",
                    projectId == null ? "ordinary" : "following project " + projectId,
                    orderHistory.getData().getRecords().size(), depotHistory.getData().getRecords().size());
        } finally {
            cleanupScope(client, projectId);
        }
    }

    private static void createOpenOrder(ChainBitXClient client, int direction, int tradeType,
                                        BigDecimal price, Long projectId) {
        Result<Object> result = client.createEntrust(EntrustRequest.builder()
                .contractId(Long.valueOf(BTC_CONTRACT_ID))
                .direction(direction)
                .tradeType(tradeType)
                .entrustPrice(tradeType == 0 ? price : null)
                .entrustAmount(TEST_NOTIONAL)
                .multiple(MAX_LEVERAGE)
                .denominatedUnit(0)
                .depotType(0)
                .depotMode(0)
                .entrustType(0)
                .projectId(projectId)
                .build());
        assertSuccess(result);
    }

    private static DepotInfo openMarketPosition(ChainBitXClient client, Long projectId)
            throws InterruptedException {
        Set<String> existingDepotIds = currentDepotIds(client, projectId);
        createOpenOrder(client, 0, 1, null, projectId);
        DepotInfo depot = awaitNewDepot(client, existingDepotIds, projectId);
        assertNotNull(depot, "Market order did not create a visible position");
        return depot;
    }

    private static String awaitNewOrderId(ChainBitXClient client, Set<String> existingIds,
                                          BigDecimal expectedPrice, Long projectId) throws InterruptedException {
        for (int attempt = 0; attempt < 10; attempt++) {
            Result<List<EntrustInfo>> result = client.getCurrentEntrust(BTC_COINS_NAME, projectId);
            assertSuccess(result);
            for (EntrustInfo order : result.getData()) {
                if (!existingIds.contains(order.getId())
                        && BTC_CONTRACT_ID.equals(order.getContractId())
                        && (projectId == null || String.valueOf(projectId).equals(order.getProjectId()))
                        && expectedPrice.compareTo(new BigDecimal(order.getEntrustPrice())) == 0) {
                    return order.getId();
                }
            }
            Thread.sleep(300);
        }
        return null;
    }

    private static boolean awaitOrderAbsent(ChainBitXClient client, String orderId, Long projectId)
            throws InterruptedException {
        for (int attempt = 0; attempt < 10; attempt++) {
            Result<List<EntrustInfo>> result = client.getCurrentEntrust(BTC_COINS_NAME, projectId);
            assertSuccess(result);
            if (result.getData().stream().noneMatch(order -> orderId.equals(order.getId()))) {
                return true;
            }
            Thread.sleep(300);
        }
        return false;
    }

    private static DepotInfo awaitNewDepot(ChainBitXClient client, Set<String> existingIds, Long projectId)
            throws InterruptedException {
        for (int attempt = 0; attempt < 20; attempt++) {
            Result<List<DepotInfo>> result = client.getCurrentDepot(BTC_COINS_NAME, projectId);
            assertSuccess(result);
            for (DepotInfo depot : result.getData()) {
                if (!existingIds.contains(depot.getId())
                        && BTC_CONTRACT_ID.equals(depot.getContractId())
                        && (projectId == null || String.valueOf(projectId).equals(depot.getProjectId()))) {
                    return depot;
                }
            }
            Thread.sleep(300);
        }
        return null;
    }

    private static boolean awaitDepotAbsent(ChainBitXClient client, String depotId, Long projectId)
            throws InterruptedException {
        for (int attempt = 0; attempt < 20; attempt++) {
            Result<List<DepotInfo>> result = client.getCurrentDepot(BTC_COINS_NAME, projectId);
            assertSuccess(result);
            if (result.getData().stream().noneMatch(depot -> depotId.equals(depot.getId()))) {
                return true;
            }
            Thread.sleep(300);
        }
        return false;
    }

    private static Set<String> currentDepotIds(ChainBitXClient client, Long projectId) {
        Result<List<DepotInfo>> result = client.getCurrentDepot(BTC_COINS_NAME, projectId);
        assertSuccess(result);
        Set<String> ids = new HashSet<>();
        for (DepotInfo depot : result.getData()) {
            ids.add(depot.getId());
        }
        return ids;
    }

    private static BigDecimal btcPrice(ChainBitXClient client) {
        Map<String, String> prices = client.getContractPrice(BTC_SYMBOL);
        assertTrue(prices.containsKey(BTC_SYMBOL));
        return new BigDecimal(prices.get(BTC_SYMBOL));
    }

    private static void assertScopeIsEmpty(ChainBitXClient client, Long projectId) {
        Result<List<EntrustInfo>> orders = client.getCurrentEntrust(BTC_COINS_NAME, projectId);
        Result<List<DepotInfo>> depots = client.getCurrentDepot(BTC_COINS_NAME, projectId);
        assertSuccess(orders);
        assertSuccess(depots);
        assertTrue(orders.getData().isEmpty(), "BTC scope has pre-existing active orders");
        assertTrue(depots.getData().isEmpty(), "BTC scope has pre-existing active positions");
    }

    private static void cleanupScope(ChainBitXClient client, Long projectId) {
        try {
            client.allCancellations(AllCancellationsRequest.builder()
                    .contractId(BTC_CONTRACT_ID).projectId(projectId).build());
        } catch (RuntimeException exception) {
            System.err.printf("Order cleanup failed for scope %s: %s%n", projectId, exception.getMessage());
        }
        try {
            client.oneLinkClose(OneLinkCloseRequest.builder()
                    .contractId(Integer.valueOf(BTC_CONTRACT_ID)).projectId(projectId).build());
        } catch (RuntimeException exception) {
            System.err.printf("Position cleanup failed for scope %s: %s%n", projectId, exception.getMessage());
        }
    }

    private static void awaitOrderRateLimit() throws InterruptedException {
        Thread.sleep(1_100);
    }

    private static HistoryDepotRequest historyRequest(Long projectId, int rows) {
        String today = LocalDate.now().toString();
        return HistoryDepotRequest.builder()
                .startTime(today)
                .endTime(today)
                .page(1)
                .rows(rows)
                .projectId(projectId)
                .build();
    }

    private static ChainBitXClient liveClient() {
        return new ChainBitXClient(ApiConfig.builder()
                .baseUrl(requiredEnv("CHAINBITX_API_BASE_URL"))
                .apiKey(requiredEnv("CHAINBITX_API_KEY"))
                .secretKey(requiredEnv("CHAINBITX_API_SECRET"))
                .connectTimeout(10_000)
                .readTimeout(30_000)
                .build());
    }

    private static FollowingProjectInfo selectFollowingProject(List<FollowingProjectInfo> projects) {
        String configuredProjectId = System.getenv("CHAINBITX_FOLLOWING_PROJECT_ID");
        if (configuredProjectId == null || configuredProjectId.isBlank()) {
            return projects.get(0);
        }
        long projectId = Long.parseLong(configuredProjectId);
        return projects.stream()
                .filter(project -> project.getProjectId() == projectId)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Configured following project is not active: " + projectId));
    }

    private static String requiredEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required");
        }
        return value;
    }

    private static long requiredLongEnv(String name) {
        return Long.parseLong(requiredEnv(name));
    }

    private static void assertSuccess(Result<?> result) {
        assertTrue(result.isSuccess(), () -> "API failed: code=" + result.getCode() + ", msg=" + result.getMsg());
    }
}
