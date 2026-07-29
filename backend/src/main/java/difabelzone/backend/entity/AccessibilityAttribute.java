package difabelzone.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "accessibility_attributes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AccessibilityAttribute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long attributeId;

    @Column(nullable = false, unique = true)
    private String name;

    private String icon;

    @Column(length = 500)
    private String description;
}
