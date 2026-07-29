package difabelzone.backend.repository;

import difabelzone.backend.entity.AccessibilityAttribute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AccessibilityAttributeRepository extends JpaRepository<AccessibilityAttribute, Long> {
    Optional<AccessibilityAttribute> findByName(String name);
}
