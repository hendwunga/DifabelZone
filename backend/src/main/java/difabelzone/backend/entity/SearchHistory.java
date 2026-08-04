package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

@Entity
@Table(name = "search_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SearchHistory {

     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long searchId;

     @ManyToOne
     @JoinColumn(name = "user_id")
     @ToString.Exclude
     private User user;

     @Column(length = 120)
     private String query;

     private LocalDateTime searchedAt;

     public SearchHistory(User user, String query) {
          this.user = user;
          this.query = query;
          this.searchedAt = LocalDateTime.now();
     }
}
