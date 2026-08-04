package difabelzone.backend.controller;

import difabelzone.backend.config.AppConstants;
import difabelzone.backend.dto.request.CreateBlogPostRequest;
import difabelzone.backend.dto.response.BlogPostDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.service.BlogPostService;
import difabelzone.backend.util.AuthUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@Tag(name = "Blog", description = "Educational content and social campaign stories about batik and disability empowerment")
public class BlogPostController {

    private final BlogPostService blogPostService;
    private final AuthUtil authUtil;

    public BlogPostController(BlogPostService blogPostService, AuthUtil authUtil) {
        this.blogPostService = blogPostService;
        this.authUtil = authUtil;
    }

    @Operation(summary = "List published posts", description = "Public endpoint to browse blog/education content")
    @GetMapping("/public/blog-posts")
    public ResponseEntity<PagedResponse<BlogPostDTO>> getPublishedPosts(
            @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
            @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size,
            @RequestParam(defaultValue = "publishedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortOrder,
            @RequestParam(required = false) String category) {
        PagedResponse<BlogPostDTO> result = blogPostService.getPublishedPosts(page, size, sortBy, sortOrder, category);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Get published post by slug", description = "Public endpoint to read a single post; increments view count")
    @GetMapping("/public/blog-posts/{slug}")
    public ResponseEntity<BlogPostDTO> getPublishedPostBySlug(@PathVariable String slug) {
        BlogPostDTO dto = blogPostService.getPublishedPostBySlug(slug);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "List blog categories")
    @GetMapping("/public/blog-categories")
    public ResponseEntity<List<String>> getCategories() {
        return ResponseEntity.ok(blogPostService.getCategories());
    }

    @Operation(summary = "Create blog post", description = "Create a draft post (admin)")
    @PostMapping("/admin/blog-posts")
    public ResponseEntity<BlogPostDTO> createPost(@Valid @RequestBody CreateBlogPostRequest request) {
        Long authorId = authUtil.loggedInUserId();
        BlogPostDTO dto = blogPostService.createPost(authorId, request);
        return new ResponseEntity<>(dto, HttpStatus.CREATED);
    }

    @Operation(summary = "Update blog post (admin)")
    @PutMapping("/admin/blog-posts/{postId}")
    public ResponseEntity<BlogPostDTO> updatePost(@PathVariable Long postId,
                                                  @Valid @RequestBody CreateBlogPostRequest request) {
        BlogPostDTO dto = blogPostService.updatePost(postId, request);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Delete blog post (admin)")
    @DeleteMapping("/admin/blog-posts/{postId}")
    public ResponseEntity<Map<String, String>> deletePost(@PathVariable Long postId) {
        blogPostService.deletePost(postId);
        return ResponseEntity.ok(Map.of("message", "Blog post deleted"));
    }

    @Operation(summary = "Publish blog post (admin)")
    @PutMapping("/admin/blog-posts/{postId}/publish")
    public ResponseEntity<BlogPostDTO> publishPost(@PathVariable Long postId) {
        BlogPostDTO dto = blogPostService.publishPost(postId);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Unpublish blog post (admin)", description = "Move a published post back to draft")
    @PutMapping("/admin/blog-posts/{postId}/unpublish")
    public ResponseEntity<BlogPostDTO> unpublishPost(@PathVariable Long postId) {
        BlogPostDTO dto = blogPostService.unpublishPost(postId);
        return ResponseEntity.ok(dto);
    }

    @Operation(summary = "Get all blog posts (admin)", description = "Include drafts, filter by status/category")
    @GetMapping("/admin/blog-posts")
    public ResponseEntity<PagedResponse<BlogPostDTO>> getAllPosts(
            @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
            @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortOrder,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category) {
        PagedResponse<BlogPostDTO> result = blogPostService.getAllPosts(page, size, sortBy, sortOrder, status, category);
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Get blog post by ID (admin)")
    @GetMapping("/admin/blog-posts/{postId}")
    public ResponseEntity<BlogPostDTO> getPostById(@PathVariable Long postId) {
        BlogPostDTO dto = blogPostService.getPostById(postId);
        return ResponseEntity.ok(dto);
    }
}
