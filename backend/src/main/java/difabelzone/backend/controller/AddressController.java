package difabelzone.backend.controller;

import difabelzone.backend.config.AppConstants;
import difabelzone.backend.entity.User;
import difabelzone.backend.dto.request.AddressDTO;
import difabelzone.backend.dto.response.PagedResponse;
import difabelzone.backend.service.AddressService;
import difabelzone.backend.util.AuthUtil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Address", description = "Shipping address management")
public class AddressController {

     private final AuthUtil authUtil;

     private final AddressService addressService;

     public AddressController(AuthUtil authUtil, AddressService addressService) {
          this.authUtil = authUtil;
          this.addressService = addressService;
     }

     @Operation(summary = "Create address", description = "Add a new shipping address")
     @PostMapping("/addresses")
     public ResponseEntity<AddressDTO> createAddress(@Valid @RequestBody AddressDTO addressDTO){
          User user = authUtil.loggedInUser();
          AddressDTO savedAddressDTO = addressService.createAddress(addressDTO, user);
          return new ResponseEntity<>(savedAddressDTO, HttpStatus.CREATED);
     }

     @Operation(summary = "Get all addresses", description = "Get all addresses in the system (Admin)")
     @GetMapping("/addresses")
     public ResponseEntity<PagedResponse<AddressDTO>> getAddresses(
             @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
             @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size,
             @RequestParam(defaultValue = "addressId") String sortBy,
             @RequestParam(defaultValue = AppConstants.SORT_DIR) String sortOrder){
          PagedResponse<AddressDTO> result = addressService.getAddressesPaginated(page, size, sortBy, sortOrder);
          return ResponseEntity.ok(result);
     }

     @Operation(summary = "Get address by ID")
     @GetMapping("/addresses/{addressId}")
     public ResponseEntity<AddressDTO> getAddressById(@PathVariable Long addressId){
          AddressDTO addressDTO = addressService.getAddressesById(addressId);
          return new ResponseEntity<>(addressDTO, HttpStatus.OK);
     }


     @Operation(summary = "Get user addresses", description = "Get addresses for the authenticated user")
     @GetMapping("/users/addresses")
     public ResponseEntity<PagedResponse<AddressDTO>> getUserAddresses(
             @RequestParam(defaultValue = AppConstants.PAGE_NUMBER) int page,
             @RequestParam(defaultValue = AppConstants.PAGE_SIZE) int size,
             @RequestParam(defaultValue = "addressId") String sortBy,
             @RequestParam(defaultValue = AppConstants.SORT_DIR) String sortOrder){
          User user = authUtil.loggedInUser();
          PagedResponse<AddressDTO> result = addressService.getUserAddressesPaginated(user, page, size, sortBy, sortOrder);
          return ResponseEntity.ok(result);
     }

     @Operation(summary = "Update address")
     @PutMapping("/addresses/{addressId}")
     public ResponseEntity<AddressDTO> updateAddress(@PathVariable Long addressId
             , @RequestBody AddressDTO addressDTO){
          Long userId = authUtil.loggedInUserId();
          AddressDTO updatedAddress = addressService.updateAddress(addressId, addressDTO, userId);
          return new ResponseEntity<>(updatedAddress, HttpStatus.OK);
     }

     @Operation(summary = "Delete address")
     @DeleteMapping("/addresses/{addressId}")
     public ResponseEntity<String> deleteAddress(@PathVariable Long addressId){
          Long userId = authUtil.loggedInUserId();
          String status = addressService.deleteAddress(addressId, userId);
          return new ResponseEntity<>(status, HttpStatus.OK);
     }
}
