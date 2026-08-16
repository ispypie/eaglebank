package com.eaglebank.test.helpers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eaglebank.account.api.CreateBankAccountRequest;
import com.eaglebank.auth.api.LoginRequest;
import com.eaglebank.user.api.CreateUserRequest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

public final class TestApiClient {

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;

    public TestApiClient(MockMvc mockMvc, ObjectMapper objectMapper) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
    }

    public AuthenticatedUser registerAndLogin(CreateUserRequest request) throws Exception {
        var registrationResult = mockMvc.perform(post("/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        var userId = objectMapper
                .readTree(registrationResult.getResponse().getContentAsString())
                .get("id")
                .asString();

        var loginRequest = new LoginRequest(request.email(), request.password());

        var loginResult = mockMvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn();

        var token = objectMapper
                .readTree(loginResult.getResponse().getContentAsString())
                .get("token")
                .asString();

        return new AuthenticatedUser(userId, token);
    }

    public String createAccount(String token, CreateBankAccountRequest request) throws Exception {

        var result = mockMvc.perform(post("/v1/accounts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .get("accountNumber")
                .asString();
    }
}
