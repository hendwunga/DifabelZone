package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Create/update blog post request payload")
public record CreateBlogPostRequest(
    @Schema(description = "Post title", example = "Mengenal Motif Batik Parang")
    @NotBlank @Size(min = 3, max = 200) String title,
    @Schema(description = "Full article content (HTML or markdown supported)", example = "<p>Parang adalah motif batik yang...</p>")
    @NotBlank @Size(min = 20) String content,
    @Schema(description = "Short summary shown on card preview", example = "Sejarah dan makna motif batik parang.")
    @Size(max = 500) String excerpt,
    @Schema(description = "Category: BATIK, PEMBERDAYAAN, BERITA, EVENT", example = "BATIK")
    @NotBlank String category,
    @Schema(description = "Cover image URL", example = "https://example.com/cover.jpg")
    @Size(max = 255) String coverImage,
    @Schema(description = "Comma-separated tags", example = "batik,motif,edukasi")
    @Size(max = 500) String tags,
    @Schema(description = "Optional custom slug; auto-generated from title if empty", example = "mengenal-motif-batik-parang")
    @Size(max = 255) String slug
) {}
