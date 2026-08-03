package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Public artisan (seller) profile")
public record ArtisanDTO(
    @Schema(description = "User ID", example = "2")
    Long userId,
    @Schema(description = "Username", example = "seller1")
    String userName,
    @Schema(description = "Store/workshop name", example = "Batik Difabel Nusantara")
    String storeName,
    @Schema(description = "Short bio/story", example = "Pengrajin batik tulis sejak 2019")
    String bio,
    @Schema(description = "Profile picture URL", example = "/api/v1/images/artisan-profiles/abc.jpg")
    String profilePicture,
    @Schema(description = "Location", example = "Cirebon, Jawa Barat")
    String location,
    @Schema(description = "Whether DOB badge is verified", example = "true")
    Boolean isDisabilityOwned,
    @Schema(description = "Disability description (only when DOB verified)", example = "Wheelchair user since 2019")
    String disabilityDescription,
    @Schema(description = "DOB badge verification time")
    LocalDateTime badgeVerifiedAt,
    @Schema(description = "Total published products", example = "6")
    long productCount
) {}
