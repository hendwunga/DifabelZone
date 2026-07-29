package difabelzone.backend.service;

import difabelzone.backend.dto.response.CategoryDTO;
import difabelzone.backend.dto.response.CategoryResponse;
import difabelzone.backend.entity.Category;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.CategoryRepository;
import difabelzone.backend.repository.ProductRepository;
import difabelzone.backend.service.impl.CategoryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    private Category category;
    private CategoryDTO categoryDTO;

    @BeforeEach
    void setUp() {
        category = new Category();
        category.setCategoryId(1L);
        category.setCategoryName("Test Category");

        categoryDTO = new CategoryDTO(1L, "Test Category");
    }

    @Test
    void getAllCategories_success() {
        Page<Category> categoryPage = mock(Page.class);
        when(categoryPage.getContent()).thenReturn(List.of(category));
        when(categoryPage.getNumber()).thenReturn(0);
        when(categoryPage.getSize()).thenReturn(10);
        when(categoryPage.getTotalElements()).thenReturn(1L);
        when(categoryPage.getTotalPages()).thenReturn(1);
        when(categoryPage.isLast()).thenReturn(true);

        when(categoryRepository.findAll(any(Pageable.class))).thenReturn(categoryPage);
        when(modelMapper.map(category, CategoryDTO.class)).thenReturn(categoryDTO);

        CategoryResponse response = categoryService.getAllCategories(0, 10, "categoryId", "asc");

        assertThat(response).isNotNull();
        assertThat(response.getContent()).hasSize(1);
        assertThat(response.getContent().get(0).categoryName()).isEqualTo("Test Category");
        assertThat(response.getPageNumber()).isZero();
        assertThat(response.getTotalElements()).isEqualTo(1L);
        verify(categoryRepository, times(1)).findAll(any(Pageable.class));
    }

    @Test
    void createCategories_success() {
        when(modelMapper.map(categoryDTO, Category.class)).thenReturn(category);
        when(categoryRepository.findByCategoryName("Test Category")).thenReturn(null);
        when(categoryRepository.save(category)).thenReturn(category);
        when(modelMapper.map(category, CategoryDTO.class)).thenReturn(categoryDTO);

        CategoryDTO result = categoryService.createCategories(categoryDTO);

        assertThat(result).isNotNull();
        assertThat(result.categoryName()).isEqualTo("Test Category");
        verify(categoryRepository, times(1)).save(category);
    }

    @Test
    void deleteCategories_success() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        doNothing().when(categoryRepository).delete(category);
        when(modelMapper.map(category, CategoryDTO.class)).thenReturn(categoryDTO);

        CategoryDTO result = categoryService.deleteCategories(1L);

        assertThat(result).isNotNull();
        assertThat(result.categoryId()).isEqualTo(1L);
        verify(categoryRepository, times(1)).delete(category);
    }

    @Test
    void deleteCategories_notFound_throwsException() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.deleteCategories(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category");
    }

    @Test
    void updateCategories_success() {
        CategoryDTO updateDTO = new CategoryDTO(null, "Updated Category");
        Category mappedCategory = new Category();
        mappedCategory.setCategoryName("Updated Category");

        Category savedCategory = new Category();
        savedCategory.setCategoryId(1L);
        savedCategory.setCategoryName("Updated Category");

        CategoryDTO expectedDTO = new CategoryDTO(1L, "Updated Category");

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(modelMapper.map(updateDTO, Category.class)).thenReturn(mappedCategory);
        when(categoryRepository.save(mappedCategory)).thenReturn(savedCategory);
        when(modelMapper.map(savedCategory, CategoryDTO.class)).thenReturn(expectedDTO);

        CategoryDTO result = categoryService.updateCategories(updateDTO, 1L);

        assertThat(result).isNotNull();
        assertThat(result.categoryName()).isEqualTo("Updated Category");
        verify(categoryRepository, times(1)).save(mappedCategory);
    }

    @Test
    void updateCategories_notFound_throwsException() {
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.updateCategories(categoryDTO, 99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category");
    }
}
