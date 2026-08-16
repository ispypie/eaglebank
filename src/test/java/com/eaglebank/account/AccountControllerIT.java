package com.eaglebank.account;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.eaglebank.IntegrationTest;
import com.eaglebank.account.api.CreateBankAccountRequest;
import com.eaglebank.account.api.UpdateBankAccountRequest;
import com.eaglebank.auth.api.LoginRequest;
import com.eaglebank.test.helpers.TestAccounts;
import com.eaglebank.test.helpers.TestApiClient;
import com.eaglebank.test.helpers.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

public class AccountControllerIT extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private TestApiClient apiClient;

    @BeforeEach
    void setUp() {
        apiClient = new TestApiClient(mockMvc, objectMapper);
    }

    @Test
    void createsAccount() throws Exception {
        var userRequest = TestUsers.John.createUserRequest();

        mockMvc.perform(post("/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userRequest)))
                .andExpect(status().isCreated());

        var loginRequest = new LoginRequest(userRequest.email(), userRequest.password());

        var loginResult = mockMvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        var token = objectMapper
                .readTree(loginResult.getResponse().getContentAsString())
                .get("token")
                .asString();

        var request = new CreateBankAccountRequest("Personal Bank Account", "personal");

        mockMvc.perform(post("/v1/accounts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber").value(matchesPattern("^01\\d{6}$")))
                .andExpect(jsonPath("$.sortCode").value("10-10-10"))
                .andExpect(jsonPath("$.name").value(request.name()))
                .andExpect(jsonPath("$.accountType").value("personal"))
                .andExpect(jsonPath("$.balance").value(0.00))
                .andExpect(jsonPath("$.currency").value("GBP"))
                .andExpect(jsonPath("$.createdTimestamp").exists())
                .andExpect(jsonPath("$.updatedTimestamp").exists());
    }

    @Test
    void getsAccount() throws Exception {
        var authenticatedUser = apiClient.registerAndLogin(TestUsers.John.createUserRequest());

        var accountNumber = apiClient.createAccount(authenticatedUser.token(), TestAccounts.Personal.createRequest());

        mockMvc.perform(get("/v1/accounts/{accountNumber}", accountNumber)
                        .header("Authorization", "Bearer " + authenticatedUser.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(accountNumber))
                .andExpect(jsonPath("$.sortCode").value("10-10-10"))
                .andExpect(jsonPath("$.name").value("Personal Bank Account"))
                .andExpect(jsonPath("$.accountType").value("personal"))
                .andExpect(jsonPath("$.balance").value(0.00))
                .andExpect(jsonPath("$.currency").value("GBP"));
    }

    @Test
    void getsOwnedAccount() throws Exception {
        var tokenJohn =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();
        var tokenBob =
                apiClient.registerAndLogin(TestUsers.Bob.createUserRequest()).token();
        var accountNumberJohn = apiClient.createAccount(tokenJohn, TestAccounts.Personal.createRequest());
        apiClient.createAccount(tokenBob, TestAccounts.Personal.createRequest());

        mockMvc.perform(get("/v1/accounts").header("Authorization", "Bearer " + tokenJohn))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accounts.length()").value(1))
                .andExpect(jsonPath("$.accounts[0].accountNumber").value(accountNumberJohn));
    }

    @Test
    void returnsNotFoundForMissingAccount() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();

        mockMvc.perform(get("/v1/accounts/{accountNumber}", "01999999").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"));
    }

    @Test
    void rejectsAccessToNonOwnedAccount() throws Exception {
        var tokenJohn =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();

        var accountNumber = apiClient.createAccount(tokenJohn, TestAccounts.Personal.createRequest());

        var tokenBob =
                apiClient.registerAndLogin(TestUsers.Bob.createUserRequest()).token();

        mockMvc.perform(get("/v1/accounts/{accountNumber}", accountNumber)
                        .header("Authorization", "Bearer " + tokenBob))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ACCOUNT_ACCESS_DENIED"));
    }

    @Test
    void updatesAccount() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();

        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());

        var request = new UpdateBankAccountRequest("Holiday Account", null);

        mockMvc.perform(patch("/v1/accounts/{accountNumber}", accountNumber)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(accountNumber))
                .andExpect(jsonPath("$.name").value("Holiday Account"))
                .andExpect(jsonPath("$.accountType").value("personal"))
                .andExpect(jsonPath("$.balance").value(0.00))
                .andExpect(jsonPath("$.currency").value("GBP"));
    }

    @Test
    void deletesAccount() throws Exception {
        var token =
                apiClient.registerAndLogin(TestUsers.John.createUserRequest()).token();

        var accountNumber = apiClient.createAccount(token, TestAccounts.Personal.createRequest());

        mockMvc.perform(delete("/v1/accounts/{accountNumber}", accountNumber)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/v1/accounts/{accountNumber}", accountNumber).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }
}
