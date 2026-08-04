package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Blog post response")
public record BlogPostDTO(
    @Schema(description = "Post ID", example = "1") Long postId,
    @Schema(description = "Post title") String title,
    @Schema(description = "URL-friendly slug", example = "mengenal-motif-batik-parang") String slug,
    @Schema(description = "Full article content") String content,
    @Schema(description = "Short summary") String excerpt,
    @Schema(description = "Cover image URL") String coverImage,
    @Schema(description = "Category: BATIK, PEMBERDAYAAN, BERITA, EVENT", example = "BATIK") String category,
    @Schema(description = "Comma-separated tags", example = "batik,motif,edukasi") String tags,
    @Schema(description = "Status: DRAFT or PUBLISHED", example = "PUBLISHED") String status,
    @Schema(description = "Author user ID", example = "1") Long authorId,
    @Schema(description = "Author username", example = "admin") String authorName,
    @Schema(description = "When the post was published", example = "2026-08-02T10:00:00") LocalDateTime publishedAt,
    @Schema(description = "Number of views", example = "42") Integer viewCount,
    @Schema(description = "Creation timestamp") LocalDateTime createdAt,
    @Schema(description = "Last update timestamp") LocalDateTime updatedAt
) {}
