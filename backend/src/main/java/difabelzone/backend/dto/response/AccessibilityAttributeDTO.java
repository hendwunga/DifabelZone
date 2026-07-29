package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Accessibility attribute for products")
public record AccessibilityAttributeDTO(
    @Schema(description = "Attribute ID", example = "1")
    Long attributeId,
    @Schema(description = "Attribute name", example = "Wheelchair Accessible")
    String name,
    @Schema(description = "Unicode icon for the attribute", example = "\u267F")
    String icon,
    @Schema(description = "Attribute description", example = "Product packaging and design accessible for wheelchair users")
    String description
) {}
