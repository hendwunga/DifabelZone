package difabelzone.backend.service;

import difabelzone.backend.dto.request.CreateBlogPostRequest;
import difabelzone.backend.dto.response.BlogPostDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.entity.*;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.BlogPostRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.impl.BlogPostServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BlogPostServiceTest {

    @Mock
    private BlogPostRepository blogPostRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private BlogPostServiceImpl blogPostService;

    private User author;
    private BlogPost post;
    private BlogPost publishedPost;
    private CreateBlogPostRequest createRequest;
    private CreateBlogPostRequest updateRequest;

    @BeforeEach
    void setUp() {
        author = new User();
        author.setUserId(1L);
        author.setUserName("admin");

        post = new BlogPost();
        post.setPostId(1L);
        post.setTitle("Mengenal Motif Batik Parang");
        post.setSlug("mengenal-motif-batik-parang");
        post.setContent("Parang adalah salah satu motif batik tertua di Indonesia.");
        post.setExcerpt("Sejarah dan makna motif batik parang.");
        post.setCategory(BlogCategory.BATIK);
        post.setTags("batik,motif");
        post.setStatus(BlogPostStatus.DRAFT);
        post.setAuthor(author);
        post.setViewCount(0);
        post.setCreatedAt(LocalDateTime.now());

        publishedPost = new BlogPost();
        publishedPost.setPostId(1L);
        publishedPost.setTitle("Mengenal Motif Batik Parang");
        publishedPost.setSlug("mengenal-motif-batik-parang");
        publishedPost.setContent("Parang adalah salah satu motif batik tertua di Indonesia.");
        publishedPost.setExcerpt("Sejarah dan makna motif batik parang.");
        publishedPost.setCategory(BlogCategory.BATIK);
        publishedPost.setStatus(BlogPostStatus.PUBLISHED);
        publishedPost.setPublishedAt(LocalDateTime.now());
        publishedPost.setAuthor(author);
        publishedPost.setViewCount(0);

        createRequest = new CreateBlogPostRequest(
                "Mengenal Motif Batik Parang",
                "Parang adalah salah satu motif batik tertua di Indonesia.",
                "Sejarah dan makna motif batik parang.",
                "BATIK",
                "https://example.com/cover.jpg",
                "batik,motif",
                null);

        updateRequest = new CreateBlogPostRequest(
                "Updated Batik Article",
                "This is an updated article content that is long enough to pass validation.",
                "Updated excerpt.",
                "BERITA",
                "https://example.com/new.jpg",
                "batik,news",
                "updated-batik-article");
    }

    @Test
    void createPost_success_autoGeneratesSlug() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(blogPostRepository.existsBySlug("mengenal-motif-batik-parang")).thenReturn(false);
        when(blogPostRepository.save(any(BlogPost.class))).thenAnswer(invocation -> {
            BlogPost p = invocation.getArgument(0);
            p.setPostId(1L);
            p.setCreatedAt(LocalDateTime.now());
            return p;
        });

        BlogPostDTO result = blogPostService.createPost(1L, createRequest);

        assertThat(result).isNotNull();
        assertThat(result.postId()).isEqualTo(1L);
        assertThat(result.slug()).isEqualTo("mengenal-motif-batik-parang");
        assertThat(result.status()).isEqualTo("DRAFT");
        assertThat(result.authorName()).isEqualTo("admin");
    }

    @Test
    void createPost_withCustomSlug_usesProvidedSlug() {
        CreateBlogPostRequest custom = new CreateBlogPostRequest(
                "Mengenal Motif Batik Parang",
                "Parang adalah salah satu motif batik tertua di Indonesia.",
                null, "BATIK", null, null, "custom-parang");

        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(blogPostRepository.existsBySlug("custom-parang")).thenReturn(false);
        when(blogPostRepository.save(any(BlogPost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BlogPostDTO result = blogPostService.createPost(1L, custom);

        assertThat(result.slug()).isEqualTo("custom-parang");
    }

    @Test
    void createPost_duplicateSlug_appendsCounter() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(author));
        when(blogPostRepository.existsBySlug("mengenal-motif-batik-parang")).thenReturn(true);
        when(blogPostRepository.existsBySlug("mengenal-motif-batik-parang-1")).thenReturn(false);
        when(blogPostRepository.save(any(BlogPost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BlogPostDTO result = blogPostService.createPost(1L, createRequest);

        assertThat(result.slug()).isEqualTo("mengenal-motif-batik-parang-1");
    }

    @Test
    void createPost_userNotFound_throwsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> blogPostService.createPost(99L, createRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User");
    }

    @Test
    void createPost_invalidCategory_throwsException() {
        CreateBlogPostRequest bad = new CreateBlogPostRequest(
                "Title here", "Some valid content that is long enough.", null,
                "GOSSIP", null, null, null);

        when(userRepository.findById(1L)).thenReturn(Optional.of(author));

        assertThatThrownBy(() -> blogPostService.createPost(1L, bad))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("Invalid category");
    }

    @Test
    void updatePost_success() {
        when(blogPostRepository.findById(1L)).thenReturn(Optional.of(post));
        when(blogPostRepository.existsBySlug("updated-batik-article")).thenReturn(false);
        when(blogPostRepository.save(any(BlogPost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BlogPostDTO result = blogPostService.updatePost(1L, updateRequest);

        assertThat(result.title()).isEqualTo("Updated Batik Article");
        assertThat(result.slug()).isEqualTo("updated-batik-article");
        assertThat(result.category()).isEqualTo("BERITA");
    }

    @Test
    void updatePost_keepsExistingSlug_whenNotProvided() {
        when(blogPostRepository.findById(1L)).thenReturn(Optional.of(post));
        when(blogPostRepository.save(any(BlogPost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BlogPostDTO result = blogPostService.updatePost(1L, createRequest);

        assertThat(result.slug()).isEqualTo("mengenal-motif-batik-parang");
    }

    @Test
    void updatePost_notFound_throwsException() {
        when(blogPostRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> blogPostService.updatePost(99L, updateRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("BlogPost");
    }

    @Test
    void publishPost_setsPublishedStatus() {
        when(blogPostRepository.findById(1L)).thenReturn(Optional.of(post));
        when(blogPostRepository.save(any(BlogPost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BlogPostDTO result = blogPostService.publishPost(1L);

        assertThat(result.status()).isEqualTo("PUBLISHED");
        assertThat(result.publishedAt()).isNotNull();
    }

    @Test
    void unpublishPost_setsDraftStatus() {
        when(blogPostRepository.findById(1L)).thenReturn(Optional.of(publishedPost));
        when(blogPostRepository.save(any(BlogPost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BlogPostDTO result = blogPostService.unpublishPost(1L);

        assertThat(result.status()).isEqualTo("DRAFT");
        assertThat(result.publishedAt()).isNull();
    }

    @Test
    void deletePost_success() {
        when(blogPostRepository.findById(1L)).thenReturn(Optional.of(post));
        doNothing().when(blogPostRepository).delete(post);

        blogPostService.deletePost(1L);

        verify(blogPostRepository, times(1)).delete(post);
    }

    @Test
    void deletePost_notFound_throwsException() {
        when(blogPostRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> blogPostService.deletePost(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getPublishedPosts_returnsPagedResponse() {
        Page<BlogPost> postPage = new PageImpl<>(
                List.of(publishedPost), PageRequest.of(0, 10), 1);
        when(blogPostRepository.findByStatus(BlogPostStatus.PUBLISHED, PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "publishedAt"))))
                .thenReturn(postPage);

        PagedResponse<BlogPostDTO> result = blogPostService.getPublishedPosts(0, 10, "publishedAt", "desc", null);

        assertThat(result).isNotNull();
        assertThat(result.content()).hasSize(1);
        assertThat(result.totalElements()).isEqualTo(1);
    }

    @Test
    void getPublishedPostBySlug_incrementsViewCount() {
        when(blogPostRepository.findBySlugAndStatus("mengenal-motif-batik-parang", BlogPostStatus.PUBLISHED))
                .thenReturn(Optional.of(publishedPost));
        when(blogPostRepository.save(any(BlogPost.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BlogPostDTO result = blogPostService.getPublishedPostBySlug("mengenal-motif-batik-parang");

        assertThat(result.viewCount()).isEqualTo(1);
        verify(blogPostRepository, times(1)).save(any(BlogPost.class));
    }

    @Test
    void getPublishedPostBySlug_notFound_throwsException() {
        when(blogPostRepository.findBySlugAndStatus("not-exist", BlogPostStatus.PUBLISHED))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> blogPostService.getPublishedPostBySlug("not-exist"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("BlogPost");
    }

    @Test
    void getCategories_returnsAllCategories() {
        List<String> categories = blogPostService.getCategories();

        assertThat(categories).containsExactlyInAnyOrder("BATIK", "PEMBERDAYAAN", "BERITA", "EVENT");
    }
}
