package difabelzone.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import difabelzone.backend.dto.response.ProductDTO;
import difabelzone.backend.entity.Category;
import difabelzone.backend.entity.Product;
import difabelzone.backend.repository.CategoryRepository;
import difabelzone.backend.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    private Category testCategory;

    @BeforeEach
    void setUp() {
        testCategory = categoryRepository.findAll().get(0);
    }

    @Test
    void getAllProducts_public_returns200() throws Exception {
        mockMvc.perform(get("/public/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void getProductById_public_returns200() throws Exception {
        Product product = Product.builder()
                .productName("Test Product")
                .description("A test product")
                .quantity(10)
                .price(BigDecimal.valueOf(100))
                .discount(BigDecimal.valueOf(10))
                .category(testCategory)
                .build();
        product = productRepository.save(product);

        mockMvc.perform(get("/public/products/{productId}", product.getProductId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productName").value("Test Product"));
    }

    @Test
    void getProductById_notFound_returns404() throws Exception {
        mockMvc.perform(get("/public/products/{productId}", 9999L))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void addProduct_admin_returns201() throws Exception {
        ProductDTO productDTO = new ProductDTO();
        productDTO.setProductName("New Product");
        productDTO.setDescription("Brand new product");
        productDTO.setQuantity(5);
        productDTO.setPrice(BigDecimal.valueOf(50));
        productDTO.setDiscount(BigDecimal.valueOf(5));

        mockMvc.perform(post("/admin/categories/{categoryId}/products", testCategory.getCategoryId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(productDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productName").value("New Product"));
    }

    @Test
    void searchProductsByKeyword_returns200() throws Exception {
        Product product = Product.builder()
                .productName("SearchableWidget")
                .description("A widget for searching")
                .quantity(10)
                .price(BigDecimal.valueOf(100))
                .discount(BigDecimal.valueOf(10))
                .category(testCategory)
                .build();
        productRepository.save(product);

        mockMvc.perform(get("/public/products/keyword/{keyword}", "Searchable"))
                .andExpect(status().isFound())
                .andExpect(jsonPath("$.content").isArray());
    }
}
