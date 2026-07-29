package difabelzone.backend.service;

import difabelzone.backend.dto.response.CategoryDTO;
import difabelzone.backend.dto.response.CategoryResponse;

public interface CategoryService {

    CategoryResponse getAllCategories(Integer pageNumber, Integer pageSize, String sortBy, String sortOrder);
    CategoryDTO createCategories(CategoryDTO categoryDTO);
    CategoryDTO deleteCategories(Long categoryId);

    CategoryDTO updateCategories(CategoryDTO categoryDTO, Long categoryId);
}
