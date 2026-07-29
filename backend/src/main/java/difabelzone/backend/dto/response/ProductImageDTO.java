package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Product image reference")
public record ProductImageDTO(
    @Schema(description = "Image ID", example = "1")
    Long imageId,
    @Schema(description = "Image filename", example = "keyboard.jpg")
    String imageName,
    @Schema(description = "Whether this is the primary image", example = "true")
    boolean isPrimary
) {}
