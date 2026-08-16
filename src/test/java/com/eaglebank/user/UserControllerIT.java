package com.eaglebank.user;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.eaglebank.IntegrationTest;
import com.eaglebank.test.helpers.TestAccounts;
import com.eaglebank.test.helpers.TestApiClient;
import com.eaglebank.test.helpers.TestUsers;
import com.eaglebank.user.api.UpdateUserRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

class UserControllerIT extends IntegrationTest {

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
    void createsUser() throws Exception {
        var request = TestUsers.John.createUserRequest();

        mockMvc.perform(post("/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(org.hamcrest.Matchers.startsWith("usr-")))
                .andExpect(jsonPath("$.name").value(request.name()))
                .andExpect(jsonPath("$.address.line1").value(request.address().line1()))
                .andExpect(jsonPath("$.address.town").value(request.address().town()))
                .andExpect(jsonPath("$.address.county").value(request.address().county()))
                .andExpect(
                        jsonPath("$.address.postcode").value(request.address().postcode()))
                .andExpect(jsonPath("$.phoneNumber").value(request.phoneNumber()))
                .andExpect(jsonPath("$.email").value(request.email()))
                .andExpect(jsonPath("$.createdTimestamp").exists())
                .andExpect(jsonPath("$.updatedTimestamp").exists())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void rejectsDuplicateUser() throws Exception {
        var request = TestUsers.John.createUserRequest();

        mockMvc.perform(post("/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("USER_ALREADY_EXISTS"));
    }

    @Test
    void getsUser() throws Exception {
        var request = TestUsers.John.createUserRequest();
        var john = apiClient.registerAndLogin(request);

        mockMvc.perform(get("/v1/users/{userId}", john.userId()).header("Authorization", "Bearer " + john.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(john.userId()))
                .andExpect(jsonPath("$.name").value(request.name()))
                .andExpect(jsonPath("$.email").value(request.email()))
                .andExpect(jsonPath("$.phoneNumber").value(request.phoneNumber()))
                .andExpect(jsonPath("$.address.line1").value(request.address().line1()))
                .andExpect(
                        jsonPath("$.address.postcode").value(request.address().postcode()))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void updatesUser() throws Exception {
        var john = apiClient.registerAndLogin(TestUsers.John.createUserRequest());

        var request = new UpdateUserRequest("John Updated", null, "+447700900999", "john.updated@example.com");

        mockMvc.perform(patch("/v1/users/{userId}", john.userId())
                        .header("Authorization", "Bearer " + john.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(john.userId()))
                .andExpect(jsonPath("$.name").value("John Updated"))
                .andExpect(jsonPath("$.phoneNumber").value("+447700900999"))
                .andExpect(jsonPath("$.email").value("john.updated@example.com"))
                .andExpect(jsonPath("$.address.line1")
                        .value(TestUsers.John.user().address().line1()))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void deletesUser() throws Exception {
        var john = apiClient.registerAndLogin(TestUsers.John.createUserRequest());

        mockMvc.perform(delete("/v1/users/{userId}", john.userId()).header("Authorization", "Bearer " + john.token()))
                .andExpect(status().isNoContent());
    }

    @Test
    void rejectsDeletingUserWithAccounts() throws Exception {
        var john = apiClient.registerAndLogin(TestUsers.John.createUserRequest());

        apiClient.createAccount(john.token(), TestAccounts.Personal.createRequest());

        mockMvc.perform(delete("/v1/users/{userId}", john.userId()).header("Authorization", "Bearer " + john.token()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USER_HAS_ACCOUNTS"));
    }
}
