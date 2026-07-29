package difabelzone.backend.service;

import difabelzone.backend.entity.User;
import difabelzone.backend.dto.request.AddressDTO;
import difabelzone.backend.dto.response.PagedResponse;

import java.util.List;

public interface AddressService {
     AddressDTO createAddress(AddressDTO addressDTO, User user);

     List<AddressDTO> getAddresses();

     PagedResponse<AddressDTO> getAddressesPaginated(int page, int size, String sortBy, String sortOrder);

     AddressDTO getAddressesById(Long addressId);

     List<AddressDTO> getUserAddresses(User user);

     PagedResponse<AddressDTO> getUserAddressesPaginated(User user, int page, int size, String sortBy, String sortOrder);

     AddressDTO updateAddress(Long addressId, AddressDTO addressDTO, Long userId);

     String deleteAddress(Long addressId, Long userId);
}
