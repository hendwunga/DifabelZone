package difabelzone.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import difabelzone.backend.dto.request.LoginRequest;
import difabelzone.backend.dto.request.SignupRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void signupUser_success() throws Exception {
        SignupRequest request = new SignupRequest();
        request.setUsername("newuser");
        request.setEmail("newuser@example.com");
        request.setPassword("Pass123!");

        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("User registered successfully! Please verify your email with the OTP sent to your inbox."));
    }

    @Test
    void signupUser_usernameTaken_returns400() throws Exception {
        SignupRequest request = new SignupRequest();
        request.setUsername("user1");
        request.setEmail("unique@example.com");
        request.setPassword("Pass123!");

        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error: Username is already taken!"));
    }

    @Test
    void signupUser_emailTaken_returns400() throws Exception {
        SignupRequest request = new SignupRequest();
        request.setUsername("uniqueuser");
        request.setEmail("user1@example.com");
        request.setPassword("Pass123!");

        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error: Email is already in use!"));
    }

    @Test
    void signinUser_success() throws Exception {
        LoginRequest request = new LoginRequest("user1", "password1", null);

        mockMvc.perform(post("/auth/signin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(header().exists("Set-Cookie"))
                .andExpect(jsonPath("$.username").value("user1"))
                .andExpect(jsonPath("$.roles").isArray());
    }

    @Test
    void signinUser_badCredentials_returns401() throws Exception {
        LoginRequest request = new LoginRequest("user1", "wrongpassword", null);

        mockMvc.perform(post("/auth/signin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithUserDetails("user1")
    void getUserDetails_authenticated_returnsUserInfo() throws Exception {
        mockMvc.perform(get("/auth/user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("user1"))
                .andExpect(jsonPath("$.roles").isArray());
    }

    @Test
    void getUserDetails_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/auth/user"))
                .andExpect(status().isUnauthorized());
    }
}
