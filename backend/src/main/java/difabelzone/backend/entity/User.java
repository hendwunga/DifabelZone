package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.*;

@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "users",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "username"),
                @UniqueConstraint(columnNames = "email")
        })
public class User extends AuditableBase {

     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     @Column(name = "user_id")
     private Long userId;

     @Column(name = "username")
     private String userName;

     @Column(name = "email")
     private String email;

     @Column(name = "password")
     private String password;

     @Column(name = "is_disability_owned")
     private Boolean isDisabilityOwned = false;

     @Column(name = "disability_description", length = 500)
     private String disabilityDescription;

     @Column(name = "badge_verified_at")
     private LocalDateTime badgeVerifiedAt;

     @Column(name = "email_verified", nullable = false)
     private Boolean emailVerified = false;

     @Column(name = "store_name", length = 100)
     private String storeName;

     @Column(name = "bio", length = 1000)
     private String bio;

     @Column(name = "profile_picture", length = 255)
     private String profilePicture;

     @Column(name = "location", length = 150)
     private String location;

     public User(String userName, String email, String password) {
          this.userName = userName;
          this.email = email;
          this.password = password;
     }

       @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE},
               fetch = FetchType.LAZY)
       @JoinTable(name = "user_role",
               joinColumns = @JoinColumn(name = "user_id"),
               inverseJoinColumns = @JoinColumn(name = "role_id"))
       @ToString.Exclude
       private Set<Role> roles = new HashSet<>();

       @OneToMany(mappedBy = "user", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, orphanRemoval = true)
       @ToString.Exclude
       private List<Address> addresses = new ArrayList<>();

      @ToString.Exclude
      @OneToOne(mappedBy = "user", cascade = { CascadeType.PERSIST, CascadeType.MERGE}, orphanRemoval = true)
      private Cart cart;

      @ToString.Exclude
      @OneToMany(mappedBy = "user",
              cascade = {CascadeType.PERSIST, CascadeType.MERGE},
              orphanRemoval = true)
      private Set<Product> products;
}
