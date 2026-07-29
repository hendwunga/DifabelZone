package difabelzone.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import difabelzone.backend.dto.response.CategoryDTO;
import difabelzone.backend.entity.Category;
import difabelzone.backend.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void getAllCategories_public_returns200() throws Exception {
        mockMvc.perform(get("/public/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content", hasSize(greaterThan(0))));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void createCategory_admin_returns201() throws Exception {
        CategoryDTO categoryDTO = new CategoryDTO(null, "Test Category");

        mockMvc.perform(post("/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(categoryDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoryName").value("Test Category"));
    }

    @Test
    @WithMockUser(username = "user1", roles = {"USER"})
    void createCategory_unauthorized_returns403() throws Exception {
        CategoryDTO categoryDTO = new CategoryDTO(null, "Unauthorized Category");

        mockMvc.perform(post("/admin/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(categoryDTO)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void updateCategory_admin_returns200() throws Exception {
        Long categoryId = categoryRepository.findAll().get(0).getCategoryId();
        CategoryDTO categoryDTO = new CategoryDTO(categoryId, "Updated Category");

        mockMvc.perform(put("/admin/categories/{categoryId}", categoryId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(categoryDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryName").value("Updated Category"));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void deleteCategory_admin_returns200() throws Exception {
        Category category = new Category();
        category.setCategoryName("Delete Me");
        category = categoryRepository.save(category);

        mockMvc.perform(delete("/admin/categories/{categoryId}", category.getCategoryId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoryName").value("Delete Me"));
    }
}
