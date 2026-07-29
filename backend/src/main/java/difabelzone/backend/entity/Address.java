package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "addresses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Address {
     @Id
     @GeneratedValue(strategy = GenerationType.IDENTITY)
     private Long addressId;

     private String street;

     private String buildingName;

     private String village;

     private String subdistrict;

     private String city;

     private String province;

     private String pincode;

     public Address(String street, String buildingName, String village, String subdistrict, String city, String province, String pincode) {
          this.street = street;
          this.buildingName = buildingName;
          this.village = village;
          this.subdistrict = subdistrict;
          this.city = city;
          this.province = province;
          this.pincode = pincode;
     }

       @ManyToOne
       @JoinColumn(name = "user_id")
       @ToString.Exclude
       private User user;
}


