package difabelzone.backend.service;

import difabelzone.backend.dto.response.UserProfileDTO;
import difabelzone.backend.dto.request.UpdateProfileDTO;

public interface UserProfileService {
     UserProfileDTO getUserProfile(String email);
     UserProfileDTO updateUserProfile(String email, UpdateProfileDTO updateProfileDTO);
     UserProfileDTO mapToDTO(difabelzone.backend.entity.User user);
}
