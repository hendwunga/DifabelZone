package difabelzone.backend.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Address payload for create/update")
public record AddressDTO(
    @Schema(description = "Address ID (null for create)", example = "1")
    Long addressId,
    @Schema(description = "Street name", example = "Jl. Merdeka No. 10")
    @NotBlank @Size(min = 5, message = "Street name must be atleast 5 characters") String street,
    @Schema(description = "Building/Complex name", example = "Gedung Difabel")
    @NotBlank @Size(min = 5, message = "Building name must be atleast 5 characters") String buildingName,
    @Schema(description = "Sub-district", example = "Kecamatan Sukamaju")
    @NotBlank @Size(min = 4, message = "Sub-District name must be atleast 4 characters") String subdistrict,
    @Schema(description = "Village/Urban village", example = "Kelurahan Sukamaju")
    @NotBlank @Size(min = 3, message = "Village name must be atleast 3 characters") String village,
    @Schema(description = "City", example = "Bandung")
    @NotBlank @Size(min = 4, message = "City name must be atleast 4 characters") String city,
    @Schema(description = "Province", example = "Jawa Barat")
    @NotBlank @Size(min = 4, message = "Province name must be atleast 4 characters") String province,
    @Schema(description = "Postal code", example = "40123")
    @NotBlank @Size(min = 5, message = "Pincode must be atleast 5 characters") String pincode
) {}
