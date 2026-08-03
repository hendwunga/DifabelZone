package difabelzone.backend.service.impl;

import difabelzone.backend.dto.request.CreateBlogPostRequest;
import difabelzone.backend.dto.response.BlogPostDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.entity.*;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.BlogPostRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.BlogPostService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Service
public class BlogPostServiceImpl implements BlogPostService {

    private final BlogPostRepository blogPostRepository;
    private final UserRepository userRepository;

    public BlogPostServiceImpl(BlogPostRepository blogPostRepository, UserRepository userRepository) {
        this.blogPostRepository = blogPostRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public BlogPostDTO createPost(Long authorId, CreateBlogPostRequest request) {
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "authorId", authorId));

        BlogPost post = new BlogPost();
        post.setAuthor(author);
        post.setTitle(request.title());
        post.setContent(request.content());
        post.setExcerpt(request.excerpt());
        post.setCoverImage(request.coverImage());
        post.setCategory(parseCategory(request.category()));
        post.setTags(request.tags());
        post.setStatus(BlogPostStatus.DRAFT);
        post.setViewCount(0);

        String slug = request.slug() != null && !request.slug().isBlank()
                ? request.slug()
                : slugify(request.title());
        post.setSlug(generateUniqueSlug(slug));

        BlogPost saved = blogPostRepository.save(post);
        return toDTO(saved);
    }

    @Override
    @Transactional
    public BlogPostDTO updatePost(Long postId, CreateBlogPostRequest request) {
        BlogPost post = findPost(postId);

        post.setTitle(request.title());
        post.setContent(request.content());
        post.setExcerpt(request.excerpt());
        post.setCoverImage(request.coverImage());
        post.setCategory(parseCategory(request.category()));
        post.setTags(request.tags());

        if (request.slug() != null && !request.slug().isBlank()
                && !request.slug().equals(post.getSlug())) {
            post.setSlug(generateUniqueSlug(request.slug()));
        }

        BlogPost saved = blogPostRepository.save(post);
        return toDTO(saved);
    }

    @Override
    @Transactional
    public void deletePost(Long postId) {
        BlogPost post = findPost(postId);
        blogPostRepository.delete(post);
    }

    @Override
    @Transactional
    public BlogPostDTO publishPost(Long postId) {
        BlogPost post = findPost(postId);
        post.setStatus(BlogPostStatus.PUBLISHED);
        post.setPublishedAt(LocalDateTime.now());
        BlogPost saved = blogPostRepository.save(post);
        return toDTO(saved);
    }

    @Override
    @Transactional
    public BlogPostDTO unpublishPost(Long postId) {
        BlogPost post = findPost(postId);
        post.setStatus(BlogPostStatus.DRAFT);
        post.setPublishedAt(null);
        BlogPost saved = blogPostRepository.save(post);
        return toDTO(saved);
    }

    @Override
    public PagedResponse<BlogPostDTO> getAllPosts(int page, int size, String sortBy, String sortOrder, String status, String category) {
        Sort sort = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<BlogPost> postPage;
        if (status != null && !status.isEmpty()) {
            BlogPostStatus postStatus = BlogPostStatus.valueOf(status.toUpperCase());
            postPage = category != null && !category.isEmpty()
                    ? blogPostRepository.findByStatusAndCategory(postStatus, parseCategory(category), pageable)
                    : blogPostRepository.findByStatus(postStatus, pageable);
        } else {
            postPage = blogPostRepository.findAll(pageable);
        }

        List<BlogPostDTO> content = postPage.getContent().stream()
                .map(this::toDTO)
                .toList();

        return new PagedResponse<>(content, postPage.getNumber(), postPage.getSize(),
                postPage.getTotalElements(), postPage.getTotalPages(), postPage.isLast());
    }

    @Override
    public BlogPostDTO getPostById(Long postId) {
        return toDTO(findPost(postId));
    }

    @Override
    public PagedResponse<BlogPostDTO> getPublishedPosts(int page, int size, String sortBy, String sortOrder, String category) {
        Sort sort = sortOrder.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<BlogPost> postPage;
        if (category != null && !category.isEmpty()) {
            postPage = blogPostRepository.findByStatusAndCategory(BlogPostStatus.PUBLISHED, parseCategory(category), pageable);
        } else {
            postPage = blogPostRepository.findByStatus(BlogPostStatus.PUBLISHED, pageable);
        }

        List<BlogPostDTO> content = postPage.getContent().stream()
                .map(this::toDTO)
                .toList();

        return new PagedResponse<>(content, postPage.getNumber(), postPage.getSize(),
                postPage.getTotalElements(), postPage.getTotalPages(), postPage.isLast());
    }

    @Override
    @Transactional
    public BlogPostDTO getPublishedPostBySlug(String slug) {
        BlogPost post = blogPostRepository.findBySlugAndStatus(slug, BlogPostStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("BlogPost", "slug", slug));

        post.setViewCount(post.getViewCount() + 1);
        BlogPost saved = blogPostRepository.save(post);
        return toDTO(saved);
    }

    @Override
    public List<String> getCategories() {
        return Arrays.stream(BlogCategory.values())
                .map(BlogCategory::name)
                .toList();
    }

    private BlogPost findPost(Long postId) {
        return blogPostRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("BlogPost", "postId", postId));
    }

    private BlogCategory parseCategory(String category) {
        try {
            return BlogCategory.valueOf(category.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new APIException("Invalid category: " + category
                    + ". Valid categories: BATIK, PEMBERDAYAAN, BERITA, EVENT");
        }
    }

    private String generateUniqueSlug(String baseSlug) {
        String slug = baseSlug;
        int counter = 1;
        while (blogPostRepository.existsBySlug(slug)) {
            slug = baseSlug + "-" + counter++;
        }
        return slug;
    }

    private String slugify(String text) {
        return text.toLowerCase(Locale.ROOT)
                .trim()
                .replaceAll("[^a-z0-9\\s-]", "")
                .replaceAll("[\\s_]+", "-")
                .replaceAll("-+", "-")
                .replaceAll("^-|-$", "");
    }

    private BlogPostDTO toDTO(BlogPost p) {
        return new BlogPostDTO(
                p.getPostId(),
                p.getTitle(),
                p.getSlug(),
                p.getContent(),
                p.getExcerpt(),
                p.getCoverImage(),
                p.getCategory().name(),
                p.getTags(),
                p.getStatus().name(),
                p.getAuthor().getUserId(),
                p.getAuthor().getUserName(),
                p.getPublishedAt(),
                p.getViewCount(),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }
}
