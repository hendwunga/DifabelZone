package difabelzone.backend.service;

import difabelzone.backend.dto.request.CreateBlogPostRequest;
import difabelzone.backend.dto.response.BlogPostDTO;
import difabelzone.backend.dto.response.PagedResponse;

import java.util.List;

public interface BlogPostService {
    BlogPostDTO createPost(Long authorId, CreateBlogPostRequest request);
    BlogPostDTO updatePost(Long postId, CreateBlogPostRequest request);
    void deletePost(Long postId);
    BlogPostDTO publishPost(Long postId);
    BlogPostDTO unpublishPost(Long postId);
    PagedResponse<BlogPostDTO> getAllPosts(int page, int size, String sortBy, String sortOrder, String status, String category);
    BlogPostDTO getPostById(Long postId);
    PagedResponse<BlogPostDTO> getPublishedPosts(int page, int size, String sortBy, String sortOrder, String category);
    BlogPostDTO getPublishedPostBySlug(String slug);
    List<String> getCategories();
}
