package difabelzone.backend.service.impl;

import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.entity.Address;
import difabelzone.backend.entity.User;
import difabelzone.backend.dto.request.AddressDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.repository.AddressRepository;
import difabelzone.backend.repository.UserRepository;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import difabelzone.backend.service.AddressService;

@Service
public class AddressServiceImpl implements AddressService {

     private final AddressRepository addressRepository;
     private final ModelMapper modelMapper;
     private final UserRepository userRepository;

     public AddressServiceImpl(AddressRepository addressRepository, ModelMapper modelMapper, UserRepository userRepository) {
          this.addressRepository = addressRepository;
          this.modelMapper = modelMapper;
          this.userRepository = userRepository;
     }


     @Override
     public AddressDTO createAddress(AddressDTO addressDTO, User user) {
          Address address = modelMapper.map(addressDTO, Address.class);
          address.setUser(user);
          List<Address> addressesList = user.getAddresses();
          addressesList.add(address);
          user.setAddresses(addressesList);
          Address savedAddress = addressRepository.save(address);
          return modelMapper.map(savedAddress, AddressDTO.class);
     }

     @Override
     public List<AddressDTO> getAddresses() {
          List<Address> addresses = addressRepository.findAll();
          return addresses.stream()
                  .map(address -> modelMapper.map(address, AddressDTO.class))
                  .toList();
     }

     @Override
     public PagedResponse<AddressDTO> getAddressesPaginated(int page, int size, String sortBy, String sortOrder) {
          Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(sortOrder), sortBy));
          Page<Address> addressPage = addressRepository.findAll(pageable);
          List<AddressDTO> content = addressPage.getContent().stream()
                  .map(address -> modelMapper.map(address, AddressDTO.class))
                  .toList();
          return new PagedResponse<>(content, addressPage.getNumber(), addressPage.getSize(),
                  addressPage.getTotalElements(), addressPage.getTotalPages(), addressPage.isLast());
     }

     @Override
     public AddressDTO getAddressesById(Long addressId) {
          Address address = addressRepository.findById(addressId)
                  .orElseThrow(() -> new ResourceNotFoundException("Address", "addressId", addressId));
          return modelMapper.map(address, AddressDTO.class);
     }

     @Override
     public List<AddressDTO> getUserAddresses(User user) {
          List<Address> addresses = user.getAddresses();
          return addresses.stream()
                  .map(address -> modelMapper.map(address, AddressDTO.class))
                  .toList();
     }

     @Override
     public PagedResponse<AddressDTO> getUserAddressesPaginated(User user, int page, int size, String sortBy, String sortOrder) {
          Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(sortOrder), sortBy));
          Page<Address> addressPage = addressRepository.findByUser(user, pageable);
          List<AddressDTO> content = addressPage.getContent().stream()
                  .map(address -> modelMapper.map(address, AddressDTO.class))
                  .toList();
          return new PagedResponse<>(content, addressPage.getNumber(), addressPage.getSize(),
                  addressPage.getTotalElements(), addressPage.getTotalPages(), addressPage.isLast());
     }

     @Override
     public AddressDTO updateAddress(Long addressId, AddressDTO addressDTO, Long userId) {
          Address addressFromDatabase = addressRepository.findById(addressId)
                  .orElseThrow(() -> new ResourceNotFoundException("Address", "addressId", addressId));

          if (!addressFromDatabase.getUser().getUserId().equals(userId)) {
               throw new APIException("You are not authorized to update this address");
          }

           addressFromDatabase.setStreet(addressDTO.street());
           addressFromDatabase.setBuildingName(addressDTO.buildingName());
           addressFromDatabase.setVillage(addressDTO.village());
           addressFromDatabase.setSubdistrict(addressDTO.subdistrict());
           addressFromDatabase.setCity(addressDTO.city());
           addressFromDatabase.setProvince(addressDTO.province());
           addressFromDatabase.setPincode(addressDTO.pincode());



          Address updatedAddress = addressRepository.save(addressFromDatabase);

          User user = addressFromDatabase.getUser();
          user.getAddresses().removeIf(address -> address.getAddressId().equals(addressId));
          user.getAddresses().add(updatedAddress);
          userRepository.save(user);

          return modelMapper.map(updatedAddress, AddressDTO.class);
     }

     @Override
     public String deleteAddress(Long addressId, Long userId) {
          Address addressFromDatabase = addressRepository.findById(addressId)
                  .orElseThrow(() -> new ResourceNotFoundException("Address", "addressId", addressId));

          if (!addressFromDatabase.getUser().getUserId().equals(userId)) {
               throw new APIException("You are not authorized to delete this address");
          }

          User user = addressFromDatabase.getUser();
          user.getAddresses().removeIf(address -> address.getAddressId().equals(addressId));
          userRepository.save(user);

          addressRepository.delete(addressFromDatabase);

          return "Address deleted successfully with addressId: " + addressId;
     }
}
