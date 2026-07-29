package difabelzone.backend.config;

import difabelzone.backend.entity.AccessibilityAttribute;
import difabelzone.backend.entity.AppRole;
import difabelzone.backend.entity.Category;
import difabelzone.backend.entity.DonationWishlist;
import difabelzone.backend.entity.Role;
import difabelzone.backend.entity.User;
import difabelzone.backend.repository.AccessibilityAttributeRepository;
import difabelzone.backend.repository.CategoryRepository;
import difabelzone.backend.repository.DonationRepository;
import difabelzone.backend.repository.DonationWishlistRepository;
import difabelzone.backend.repository.RoleRepository;
import difabelzone.backend.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CategoryRepository categoryRepository;
    private final AccessibilityAttributeRepository accessibilityAttributeRepository;
    private final DonationWishlistRepository donationWishlistRepository;
    private final DonationRepository donationRepository;

    public DataInitializer(RoleRepository roleRepository,
                           UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           CategoryRepository categoryRepository,
                           AccessibilityAttributeRepository accessibilityAttributeRepository,
                           DonationWishlistRepository donationWishlistRepository,
                           DonationRepository donationRepository) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.categoryRepository = categoryRepository;
        this.accessibilityAttributeRepository = accessibilityAttributeRepository;
        this.donationWishlistRepository = donationWishlistRepository;
        this.donationRepository = donationRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role userRole = roleRepository.findByRoleName(AppRole.ROLE_USER)
                .orElseGet(() -> roleRepository.save(new Role(AppRole.ROLE_USER)));

        Role sellerRole = roleRepository.findByRoleName(AppRole.ROLE_SELLER)
                .orElseGet(() -> roleRepository.save(new Role(AppRole.ROLE_SELLER)));

        Role adminRole = roleRepository.findByRoleName(AppRole.ROLE_ADMIN)
                .orElseGet(() -> roleRepository.save(new Role(AppRole.ROLE_ADMIN)));

        Set<Role> userRoles = Set.of(userRole);
        Set<Role> sellerRoles = Set.of(sellerRole);
        Set<Role> adminRoles = Set.of(userRole, sellerRole, adminRole);

        if (!userRepository.existsByUserName("user1")) {
            User user1 = new User("user1", "user1@example.com", passwordEncoder.encode("password1"));
            user1.setRoles(userRoles);
            userRepository.save(user1);
        } else {
            userRepository.findByUserName("user1").ifPresent(user -> {
                if (!user.getRoles().equals(userRoles)) {
                    user.setRoles(userRoles);
                    userRepository.save(user);
                }
            });
        }

        if (!userRepository.existsByUserName("seller1")) {
            User seller1 = new User("seller1", "seller1@example.com", passwordEncoder.encode("password2"));
            seller1.setRoles(sellerRoles);
            seller1.setIsDisabilityOwned(true);
            seller1.setDisabilityDescription("Wheelchair user since 2019, runs an accessible clothing brand");
            seller1.setBadgeVerifiedAt(java.time.LocalDateTime.now());
            userRepository.save(seller1);
        } else {
            userRepository.findByUserName("seller1").ifPresent(seller -> {
                if (!seller.getRoles().equals(sellerRoles)) {
                    seller.setRoles(sellerRoles);
                    userRepository.save(seller);
                }
            });
        }

        if (!userRepository.existsByUserName("admin")) {
            User admin = new User("admin", "admin@example.com", passwordEncoder.encode("adminPass"));
            admin.setRoles(adminRoles);
            userRepository.save(admin);
        } else {
            userRepository.findByUserName("admin").ifPresent(admin -> {
                if (!admin.getRoles().equals(adminRoles)) {
                    admin.setRoles(adminRoles);
                    userRepository.save(admin);
                }
            });
        }

        seedCategories();
        seedAccessibilityAttributes();
        seedDonationWishlists();
    }

    private void seedAccessibilityAttributes() {
        var attributes = List.of(
            new Object[]{"Wheelchair Accessible", "\u267F", "Product packaging and design accessible for wheelchair users"},
            new Object[]{"Braille Packaging", "\u2803", "Product packaging includes braille labeling"},
            new Object[]{"Sign Language Video", "\uD83E\uDD1F", "Product description available in sign language video"},
            new Object[]{"Hearing Loop Compatible", "\uD83E\uDD7B", "Device supports hearing loop/telecoil connectivity"},
            new Object[]{"Large Print", "\uD83D\uDCC4", "Packaging and instructions available in large print"},
            new Object[]{"Easy Grip", "\uD83E\uDD32", "Designed with ergonomic grip for limited hand mobility"},
            new Object[]{"Voice Controlled", "\uD83C\uDF99\uFE0F", "Compatible with voice control systems"},
            new Object[]{"Screen Reader Friendly", "\uD83D\uDCD6", "Digital content compatible with screen readers"}
        );

        for (var attr : attributes) {
            String name = (String) attr[0];
            if (accessibilityAttributeRepository.findByName(name).isEmpty()) {
                var entity = new AccessibilityAttribute();
                entity.setName(name);
                entity.setIcon((String) attr[1]);
                entity.setDescription((String) attr[2]);
                accessibilityAttributeRepository.save(entity);
            }
        }
    }

    private void seedDonationWishlists() {
        if (donationWishlistRepository.count() > 0) return;

        userRepository.findByUserName("user1").ifPresent(user -> {
            var wishlist = new DonationWishlist();
            wishlist.setUser(user);
            wishlist.setTitle("Need a Wheelchair for Daily Mobility");
            wishlist.setStory("I am a polio survivor and have difficulty walking. My current wheelchair is broken and I cannot afford a new one. A lightweight wheelchair would let me go to work and take care of my family.");
            wishlist.setTargetAmount(BigDecimal.valueOf(3500000));
            wishlist.setCollectedAmount(BigDecimal.valueOf(1200000));
            wishlist.setStatus(DonationWishlist.WishlistStatus.ACTIVE);
            donationWishlistRepository.save(wishlist);
        });

        userRepository.findByUserName("seller1").ifPresent(user -> {
            var wishlist = new DonationWishlist();
            wishlist.setUser(user);
            wishlist.setTitle("Hearing Aid for My Child");
            wishlist.setStory("My daughter was born with hearing impairment. The doctor recommended a quality hearing aid but it costs Rp 8 million which is beyond our budget. Help us give her the gift of sound.");
            wishlist.setTargetAmount(BigDecimal.valueOf(8000000));
            wishlist.setCollectedAmount(BigDecimal.valueOf(500000));
            wishlist.setStatus(DonationWishlist.WishlistStatus.ACTIVE);
            donationWishlistRepository.save(wishlist);
        });
    }

    private void seedCategories() {
        List<String> categoryNames = List.of(
                "Electronics",
                "Fashion",
                "Home & Living",
                "Health & Beauty",
                "Books"
        );

        for (String name : categoryNames) {
            if (categoryRepository.findByCategoryName(name) == null) {
                Category category = new Category();
                category.setCategoryName(name);
                categoryRepository.save(category);
            }
        }
    }
}
