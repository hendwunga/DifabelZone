package difabelzone.backend.service;

import difabelzone.backend.dto.request.AddressDTO;
import difabelzone.backend.entity.Address;
import difabelzone.backend.entity.User;
import difabelzone.backend.exception.APIException;
import difabelzone.backend.exception.ResourceNotFoundException;
import difabelzone.backend.repository.AddressRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.service.impl.AddressServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @Mock
    private AddressRepository addressRepository;
    @Mock
    private ModelMapper modelMapper;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AddressServiceImpl addressService;

    private User user;
    private Address address;
    private AddressDTO addressDTO;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUserId(1L);
        user.setUserName("testuser");
        user.setEmail("test@example.com");
        user.setAddresses(new ArrayList<>());

        address = new Address();
        address.setAddressId(1L);
        address.setStreet("Test St");
        address.setBuildingName("Test Building");
        address.setVillage("Test Village");
        address.setSubdistrict("Test Subdistrict");
        address.setCity("Test City");
        address.setProvince("Test Province");
        address.setPincode("12345");
        address.setUser(user);

        addressDTO = new AddressDTO(
                1L, "Test St", "Test Building", "Test Subdistrict",
                "Test Village", "Test City", "Test Province", "12345"
        );
    }

    @Test
    void createAddress_success() {
        when(modelMapper.map(addressDTO, Address.class)).thenReturn(address);
        when(addressRepository.save(any(Address.class))).thenReturn(address);
        when(modelMapper.map(address, AddressDTO.class)).thenReturn(addressDTO);

        AddressDTO result = addressService.createAddress(addressDTO, user);

        assertThat(result).isNotNull();
        assertThat(result.street()).isEqualTo("Test St");
        verify(addressRepository, times(1)).save(any(Address.class));
    }

    @Test
    void getAddressById_success() {
        when(addressRepository.findById(1L)).thenReturn(Optional.of(address));
        when(modelMapper.map(address, AddressDTO.class)).thenReturn(addressDTO);

        AddressDTO result = addressService.getAddressesById(1L);

        assertThat(result).isNotNull();
        assertThat(result.addressId()).isEqualTo(1L);
    }

    @Test
    void getAddressById_notFound_throwsException() {
        when(addressRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressService.getAddressesById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Address");
    }

    @Test
    void getAddresses_returnsList() {
        when(addressRepository.findAll()).thenReturn(List.of(address));
        when(modelMapper.map(address, AddressDTO.class)).thenReturn(addressDTO);

        List<AddressDTO> result = addressService.getAddresses();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).addressId()).isEqualTo(1L);
    }

    @Test
    void getUserAddresses_returnsList() {
        user.setAddresses(List.of(address));
        when(modelMapper.map(address, AddressDTO.class)).thenReturn(addressDTO);

        List<AddressDTO> result = addressService.getUserAddresses(user);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).addressId()).isEqualTo(1L);
    }

    @Test
    void updateAddress_success() {
        when(addressRepository.findById(1L)).thenReturn(Optional.of(address));

        AddressDTO updateDTO = new AddressDTO(
                null, "Updated St", "Updated Building", "Updated Subdistrict",
                "Updated Village", "Updated City", "Updated Province", "54321"
        );

        Address updatedAddress = new Address();
        updatedAddress.setAddressId(1L);
        updatedAddress.setStreet("Updated St");
        updatedAddress.setBuildingName("Updated Building");
        updatedAddress.setVillage("Updated Village");
        updatedAddress.setSubdistrict("Updated Subdistrict");
        updatedAddress.setCity("Updated City");
        updatedAddress.setProvince("Updated Province");
        updatedAddress.setPincode("54321");
        updatedAddress.setUser(user);

        AddressDTO updatedDTO = new AddressDTO(
                1L, "Updated St", "Updated Building", "Updated Subdistrict",
                "Updated Village", "Updated City", "Updated Province", "54321"
        );

        when(addressRepository.save(any(Address.class))).thenReturn(updatedAddress);
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(modelMapper.map(updatedAddress, AddressDTO.class)).thenReturn(updatedDTO);

        AddressDTO result = addressService.updateAddress(1L, updateDTO, 1L);

        assertThat(result.street()).isEqualTo("Updated St");
        verify(addressRepository, times(1)).save(any(Address.class));
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void updateAddress_notFound_throwsException() {
        when(addressRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressService.updateAddress(99L, addressDTO, 1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Address");
    }

    @Test
    void updateAddress_notOwner_throwsException() {
        User otherUser = new User();
        otherUser.setUserId(2L);
        address.setUser(otherUser);

        when(addressRepository.findById(1L)).thenReturn(Optional.of(address));

        assertThatThrownBy(() -> addressService.updateAddress(1L, addressDTO, 1L))
                .isInstanceOf(APIException.class)
                .hasMessageContaining("not authorized");
    }

    @Test
    void deleteAddress_success() {
        when(addressRepository.findById(1L)).thenReturn(Optional.of(address));
        doNothing().when(addressRepository).delete(any(Address.class));
        when(userRepository.save(any(User.class))).thenReturn(user);

        String result = addressService.deleteAddress(1L, 1L);

        assertThat(result).contains("deleted successfully");
        verify(addressRepository, times(1)).delete(address);
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    void deleteAddress_notFound_throwsException() {
        when(addressRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressService.deleteAddress(99L, 1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Address");
    }
}
