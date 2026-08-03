package difabelzone.backend.repository;

import difabelzone.backend.entity.SearchHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SearchHistoryRepository extends JpaRepository<SearchHistory, Long> {

     List<SearchHistory> findTop20ByUserUserIdOrderBySearchedAtDesc(Long userId);

     List<SearchHistory> findByUserUserIdOrderBySearchedAtDesc(Long userId);
}
