package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Artisan profile update payload (all fields optional)")
public record UpdateArtisanProfileDTO(
    @Schema(description = "Store/workshop display name", example = "Batik Difabel Nusantara")
    @Size(max = 100, message = "Store name must be at most 100 characters") String storeName,
    @Schema(description = "Short bio/story about the artisan", example = "Pengrajin batik tulis sejak 2019")
    @Size(max = 1000, message = "Bio must be at most 1000 characters") String bio,
    @Schema(description = "Location", example = "Cirebon, Jawa Barat")
    @Size(max = 150, message = "Location must be at most 150 characters") String location
) {}
