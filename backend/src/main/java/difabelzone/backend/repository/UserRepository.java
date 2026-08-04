package difabelzone.backend.repository;

import difabelzone.backend.entity.AppRole;
import difabelzone.backend.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

     @EntityGraph(attributePaths = {"roles"})
     Optional<User> findByUserName(String username);

     Boolean existsByUserName(String username);

     Boolean existsByEmail(String email);

      @EntityGraph(attributePaths = {"roles"})
      Optional<User> findByEmail(String email);

      @EntityGraph(attributePaths = {"roles"})
      List<User> findByIsDisabilityOwnedTrueAndBadgeVerifiedAtIsNull();

      @Query("select distinct u from User u join u.roles r where r.roleName = :roleName")
      Page<User> findByRoleName(@Param("roleName") AppRole roleName, Pageable pageable);
}
