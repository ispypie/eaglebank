package com.eaglebank.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.eaglebank.IntegrationTest;
import com.eaglebank.test.helpers.TestAccounts;
import com.eaglebank.test.helpers.TestApiClient;
import com.eaglebank.test.helpers.TestUsers;
import com.eaglebank.transaction.api.CreateTransactionRequest;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

public class TransactionControllerIT extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private TestApiClient apiClient = new TestApiClient(mockMvc, objectMapper);

    @BeforeEach
    void setUp() {
        apiClient = new TestApiClient(mockMvc, objectMapper);
    }

    @Test
    void createsDepositAndUpdatesBalance() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();

        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());

        var request = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "deposit", "Initial deposit");

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(startsWith("tan-")))
                .andExpect(jsonPath("$.amount").value(100.00))
                .andExpect(jsonPath("$.currency").value("GBP"))
                .andExpect(jsonPath("$.type").value("deposit"))
                .andExpect(jsonPath("$.reference").value("Initial deposit"))
                .andExpect(jsonPath("$.userId").exists())
                .andExpect(jsonPath("$.createdTimestamp").exists());

        mockMvc.perform(get("/v1/accounts/{accountNumber}", accountNumber).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(100.00));
    }

    @Test
    void createsWithdrawalAndUpdatesBalance() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();

        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());

        var deposit = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "deposit", "Initial deposit");

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deposit)))
                .andExpect(status().isCreated());

        var withdrawal = new CreateTransactionRequest(new BigDecimal("40.00"), "GBP", "withdrawal", "Cash withdrawal");

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(withdrawal)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(startsWith("tan-")))
                .andExpect(jsonPath("$.amount").value(40.00))
                .andExpect(jsonPath("$.type").value("withdrawal"))
                .andExpect(jsonPath("$.reference").value("Cash withdrawal"));

        mockMvc.perform(get("/v1/accounts/{accountNumber}", accountNumber).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(60.00));
    }

    @Test
    void rejectsWithdrawalWithInsufficientFunds() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();

        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());

        var withdrawal = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "withdrawal", "Cash withdrawal");

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(withdrawal)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"));

        mockMvc.perform(get("/v1/accounts/{accountNumber}", accountNumber).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0.00));
    }

    @Test
    void rejectsInvalidTransactionAmount() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();
        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());
        var request = new CreateTransactionRequest(new BigDecimal("10.001"), "GBP", "deposit", null);

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void requiresIdempotencyKey() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();
        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());
        var request = new CreateTransactionRequest(new BigDecimal("10.00"), "GBP", "deposit", null);

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_IDEMPOTENCY_KEY"));
    }

    @Test
    void replaysTransactionWithoutUpdatingBalanceTwice() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();
        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());
        var request = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "deposit", "Retryable");
        var requestBody = objectMapper.writeValueAsString(request);

        var first = createTransaction(token, accountNumber, "replay-key", requestBody);
        var replay = createTransaction(token, accountNumber, "replay-key", requestBody);

        assertThat(replay.getResponse().getHeader("Idempotency-Replayed")).isEqualTo("true");
        assertThat(transactionId(replay)).isEqualTo(transactionId(first));

        assertAccountState(token, accountNumber, 100.00, 1);
    }

    @Test
    void rejectsIdempotencyKeyReusedForDifferentRequest() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();
        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());
        var first = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "deposit", "First");
        var different = new CreateTransactionRequest(new BigDecimal("50.00"), "GBP", "deposit", "Different");

        createTransaction(token, accountNumber, "conflict-key", objectMapper.writeValueAsString(first));

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "conflict-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(different)))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));

        assertAccountState(token, accountNumber, 100.00, 1);
    }

    @Test
    void allowsSameIdempotencyKeyOnDifferentAccounts() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();
        var firstAccount = apiClient.createAccount(token, TestAccounts.Personal.createRequest());
        var secondAccount = apiClient.createAccount(token, TestAccounts.Personal.createRequest());
        var request = new CreateTransactionRequest(new BigDecimal("10.00"), "GBP", "deposit", null);
        var requestBody = objectMapper.writeValueAsString(request);

        var first = createTransaction(token, firstAccount, "account-scoped-key", requestBody);
        var second = createTransaction(token, secondAccount, "account-scoped-key", requestBody);

        assertThat(transactionId(second)).isNotEqualTo(transactionId(first));
        assertAccountState(token, firstAccount, 10.00, 1);
        assertAccountState(token, secondAccount, 10.00, 1);
    }

    @Test
    void doesNotConsumeIdempotencyKeyWhenTransactionFails() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();
        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());
        var withdrawal = new CreateTransactionRequest(new BigDecimal("50.00"), "GBP", "withdrawal", null);

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "retry-after-failure")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(withdrawal)))
                .andExpect(status().isUnprocessableContent());

        var deposit = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "deposit", null);
        createTransaction(token, accountNumber, "fund-account", objectMapper.writeValueAsString(deposit));
        createTransaction(token, accountNumber, "retry-after-failure", objectMapper.writeValueAsString(withdrawal));

        assertAccountState(token, accountNumber, 50.00, 2);
    }

    @Test
    void serializesConcurrentRequestsWithSameIdempotencyKey() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();
        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());
        var request = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "deposit", "Concurrent");
        var requestBody = objectMapper.writeValueAsString(request);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);

        try {
            var task = (java.util.concurrent.Callable<MvcResult>) () -> {
                ready.countDown();
                start.await();
                return createTransaction(token, accountNumber, "concurrent-key", requestBody);
            };
            var firstFuture = executor.submit(task);
            var secondFuture = executor.submit(task);

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            var first = firstFuture.get(10, TimeUnit.SECONDS);
            var second = secondFuture.get(10, TimeUnit.SECONDS);

            assertThat(transactionId(second)).isEqualTo(transactionId(first));
            assertThat(new String[] {
                        first.getResponse().getHeader("Idempotency-Replayed"),
                        second.getResponse().getHeader("Idempotency-Replayed")
                    })
                    .containsExactlyInAnyOrder(null, "true");
        } finally {
            executor.shutdownNow();
        }

        assertAccountState(token, accountNumber, 100.00, 1);
    }

    @Test
    void rollsBackBalanceWhenTransactionInsertFails() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();
        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());
        var request = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "deposit", "x".repeat(256));

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("DATABASE_ERROR"));

        mockMvc.perform(get("/v1/accounts/{accountNumber}", accountNumber).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(0.00));

        mockMvc.perform(get("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions").isEmpty());
    }

    @Test
    void listsTransactions() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();

        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());

        var deposit = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "deposit", "Initial deposit");

        var withdrawal = new CreateTransactionRequest(new BigDecimal("40.00"), "GBP", "withdrawal", "Cash withdrawal");

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deposit)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(withdrawal)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions.length()").value(2))
                .andExpect(jsonPath("$.transactions[0].type").value("withdrawal"))
                .andExpect(jsonPath("$.transactions[0].amount").value(40.00))
                .andExpect(jsonPath("$.transactions[1].type").value("deposit"))
                .andExpect(jsonPath("$.transactions[1].amount").value(100.00));
    }

    @Test
    void getTransaction() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();

        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());

        var deposit = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "deposit", "Initial deposit");

        var result = mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deposit)))
                .andExpect(status().isCreated())
                .andReturn();

        var transactionId = objectMapper
                .readTree(result.getResponse().getContentAsString())
                .get("id")
                .asString();

        mockMvc.perform(get("/v1/accounts/{accountNumber}/transactions/{transactionId}", accountNumber, transactionId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(transactionId))
                .andExpect(jsonPath("$.amount").value(100.00))
                .andExpect(jsonPath("$.currency").value("GBP"))
                .andExpect(jsonPath("$.type").value("deposit"))
                .andExpect(jsonPath("$.reference").value("Initial deposit"));
    }

    private MvcResult createTransaction(String token, String accountNumber, String idempotencyKey, String requestBody)
            throws Exception {
        return mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", idempotencyKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn();
    }

    private String transactionId(MvcResult result) throws Exception {
        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .get("id")
                .asString();
    }

    private void assertAccountState(String token, String accountNumber, double balance, int transactionCount)
            throws Exception {
        mockMvc.perform(get("/v1/accounts/{accountNumber}", accountNumber).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(balance));

        mockMvc.perform(get("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions.length()").value(transactionCount));
    }
}
