package difabelzone.backend.repository;

import difabelzone.backend.entity.BlogCategory;
import difabelzone.backend.entity.BlogPost;
import difabelzone.backend.entity.BlogPostStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BlogPostRepository extends JpaRepository<BlogPost, Long> {

    @EntityGraph(attributePaths = {"author"})
    Page<BlogPost> findByStatus(BlogPostStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"author"})
    Page<BlogPost> findByStatusAndCategory(BlogPostStatus status, BlogCategory category, Pageable pageable);

    @EntityGraph(attributePaths = {"author"})
    @Override
    Page<BlogPost> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"author"})
    @Override
    Optional<BlogPost> findById(Long id);

    @EntityGraph(attributePaths = {"author"})
    Optional<BlogPost> findBySlug(String slug);

    @EntityGraph(attributePaths = {"author"})
    Optional<BlogPost> findBySlugAndStatus(String slug, BlogPostStatus status);

    boolean existsBySlug(String slug);
}
