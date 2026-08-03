package difabelzone.backend.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityScheme.Type;
import io.swagger.v3.oas.models.security.SecurityScheme.In;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Configuration
public class SwaggerConfig {

     @Bean
     public OpenAPI customOpenAPI(){
          return new OpenAPI().info(new Info().title("E-Commerce DifabelZone Application")
                          .description("Backend APIs for E-Commerce app")
                          .version("v1.0.0")
                          .contact(new Contact().name("Hendro Wunga").url("https://github.com/hendrowunga/DifabelZone").email("hendrowunga073@gmail.com"))
                          .license(new License().name("License").url("/")))
                  .tags(apiTags())
                  .addSecurityItem(new SecurityRequirement().addList("JWT Cookie"))
                  .schemaRequirement("JWT Cookie", new SecurityScheme()
                          .type(Type.HTTP)
                          .scheme("bearer")
                          .bearerFormat("JWT")
                          .description("JWT authentication via HttpOnly cookie named 'difabelZoneToken'"))
                  .externalDocs(new ExternalDocumentation().description("E-Commerce App Documentation")
                          .url("http://localhost:8088/api/v1/swagger-ui/index.html"));
     }

     @Bean
     public OpenApiCustomizer openApiCustomizer() {
          return openApi -> {
               List<String> order = apiTagNames();
               Map<String, Tag> tagsByName = openApi.getTags() != null
                       ? openApi.getTags().stream().collect(Collectors.toMap(Tag::getName, t -> t))
                       : Map.of();

               List<Tag> orderedTags = new ArrayList<>();
               for (String name : order) {
                    Tag tag = tagsByName.get(name);
                    if (tag != null) {
                         orderedTags.add(tag);
                         tagsByName.remove(name);
                    }
               }
               orderedTags.addAll(tagsByName.values());
               openApi.setTags(orderedTags);

               if (openApi.getPaths() != null) {
                    Paths current = openApi.getPaths();
                    Paths reordered = new Paths();
                    Map<String, PathItem> remaining = new LinkedHashMap<>(current);
                    for (String name : order) {
                         var it = remaining.entrySet().iterator();
                         while (it.hasNext()) {
                              Map.Entry<String, PathItem> entry = it.next();
                              if (belongsToTag(entry.getValue(), name)) {
                                   reordered.addPathItem(entry.getKey(), entry.getValue());
                                   it.remove();
                              }
                         }
                    }
                    remaining.forEach(reordered::addPathItem);
                    openApi.setPaths(reordered);
               }
          };
     }

     private boolean belongsToTag(PathItem item, String tagName) {
          List<Function<PathItem, io.swagger.v3.oas.models.Operation>> getters = List.of(
                  PathItem::getGet, PathItem::getPut, PathItem::getPost,
                  PathItem::getDelete, PathItem::getOptions, PathItem::getHead,
                  PathItem::getPatch, PathItem::getTrace);
          for (Function<PathItem, io.swagger.v3.oas.models.Operation> getter : getters) {
               io.swagger.v3.oas.models.Operation op = getter.apply(item);
               if (op != null && op.getTags() != null && op.getTags().contains(tagName)) {
                    return true;
               }
          }
          return false;
     }

     private List<Tag> apiTags() {
          return List.of(
                  tag("OpenAPI Export", "Download OpenAPI specification for frontend development"),
                  tag("Authentication", "User registration, login, and logout"),
                  tag("Email Verification", "Email verification via 6-digit OTP"),
                  tag("User Profile", "User profile management"),
                  tag("Category", "Product category management"),
                  tag("Product", "Product CRUD and search operations"),
                  tag("Product Image", "Manage product image gallery"),
                  tag("Review", "Product reviews and ratings"),
                  tag("Artisan Profile", "Public artisan storefront and seller profile management"),
                  tag("Wishlist", "User wishlist management"),
                  tag("Cart", "Shopping cart management"),
                  tag("Address", "Shipping address management"),
                  tag("Coupon", "Discount coupon management (admin) and application (user)"),
                  tag("Order", "Order placement and history"),
                  tag("Order Status", "Order status tracking and updates"),
                  tag("Payment", "Midtrans payment integration (Snap, status polling, webhook)"),
                  tag("Payment Proof", "Manual bank transfer proof upload and admin verification"),
                  tag("Custom Order", "Personalized batik custom order requests"),
                  tag("Flash Sale", "Flash sale management"),
                  tag("Donation Wishlist", "Public donation wishlists for assistive devices"),
                  tag("History & Recommendations", "Search history, recently viewed products, and accessibility-based recommendations"),
                  tag("Message", "Messaging between users"),
                  tag("Notification", "User notifications management"),
                  tag("Blog", "Educational content and social campaign stories about batik and disability empowerment"),
                  tag("Admin Badge", "Admin manages Disability-Owned Business (DOB) badge verification"),
                  tag("Dashboard", "Admin dashboard statistics"),
                  tag("Sales Report", "Sales reporting and analytics (Admin only)"));
     }

     private List<String> apiTagNames() {
          return apiTags().stream().map(Tag::getName).toList();
     }

     private Tag tag(String name, String description) {
          return new Tag().name(name).description(description);
     }
}
