package com.eaglebank.transaction;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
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
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deposit)))
                .andExpect(status().isCreated());

        var withdrawal = new CreateTransactionRequest(new BigDecimal("40.00"), "GBP", "withdrawal", "Cash withdrawal");

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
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
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void rollsBackBalanceWhenTransactionInsertFails() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();
        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());
        var request = new CreateTransactionRequest(new BigDecimal("100.00"), "GBP", "deposit", "x".repeat(256));

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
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
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deposit)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/v1/accounts/{accountNumber}/transactions", accountNumber)
                        .header("Authorization", "Bearer " + token)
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
}
