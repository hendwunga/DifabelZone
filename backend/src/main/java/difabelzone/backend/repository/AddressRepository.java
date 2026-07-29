package difabelzone.backend.repository;

import difabelzone.backend.entity.Address;
import difabelzone.backend.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;


public interface AddressRepository extends JpaRepository<Address, Long> {
     Page<Address> findByUser(User user, Pageable pageable);
}
