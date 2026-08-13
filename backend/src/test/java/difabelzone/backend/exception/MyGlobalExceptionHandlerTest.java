package difabelzone.backend.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Import(MyGlobalExceptionHandlerTest.TestController.class)
class MyGlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @RestController
    static class TestController {

        @GetMapping("/test/resource-not-found")
        void resourceNotFound() {
            throw new ResourceNotFoundException("Test", "id", 1L);
        }

        @GetMapping("/test/api-exception")
        void apiException() {
            throw new APIException("Bad request error");
        }

        @GetMapping("/test/data-integrity")
        void dataIntegrity() {
            throw new DataIntegrityViolationException("Data conflict");
        }

        @GetMapping("/test/runtime-exception")
        void runtimeException() {
            throw new RuntimeException("Unexpected error");
        }

        @GetMapping("/test/argument-type-mismatch")
        void argumentTypeMismatch(@RequestParam Long id) {
        }
    }

    @Test
    @WithMockUser
    void handleResourceNotFound_returns404() throws Exception {
        mockMvc.perform(get("/test/resource-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Test not found with id: 1"));
    }

    @Test
    @WithMockUser
    void handleAPIException_returns400() throws Exception {
        mockMvc.perform(get("/test/api-exception"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Bad request error"));
    }

    @Test
    @WithMockUser
    void handleDataIntegrityViolation_returns409() throws Exception {
        mockMvc.perform(get("/test/data-integrity"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Data Conflict"))
                .andExpect(jsonPath("$.message").value("Data already exists or violates constraints"));
    }

    @Test
    @WithMockUser
    void handleGenericException_returns500() throws Exception {
        mockMvc.perform(get("/test/runtime-exception"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }

    @Test
    @WithMockUser
    void handleArgumentTypeMismatch_returns400() throws Exception {
        mockMvc.perform(get("/test/argument-type-mismatch").param("id", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Invalid Argument"))
                .andExpect(jsonPath("$.message").value("id should be of type Long"));
    }

    @Test
    @WithMockUser
    void handleMissingRequestParameter_returns400() throws Exception {
        mockMvc.perform(get("/test/argument-type-mismatch"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Missing Request Parameter"))
                .andExpect(jsonPath("$.message").value("id is required"));
    }

    @Test
    @WithMockUser
    void handleNoResourceFound_returns404() throws Exception {
        mockMvc.perform(get("/test/nonexistent-endpoint"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    @WithMockUser
    void handleMethodNotSupported_returns405() throws Exception {
        mockMvc.perform(post("/test/resource-not-found"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("Method Not Allowed"));
    }
}
