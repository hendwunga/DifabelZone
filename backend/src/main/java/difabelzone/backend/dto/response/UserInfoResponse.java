package difabelzone.backend.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Authentication response with user info and JWT tokens")
public class UserInfoResponse {
     @Schema(description = "User ID", example = "1")
     private Long id;
     @Schema(description = "JWT access token")
     private String jwtToken;
     @Schema(description = "JWT refresh token for obtaining new access tokens")
     private String refreshToken;
     @Schema(description = "Username", example = "user1")
     private String username;
     @Schema(description = "Assigned roles", example = "[\"ROLE_USER\", \"ROLE_SELLER\"]")
     private List<String> roles;

     public UserInfoResponse(Long id, String username, List<String> roles, String jwtToken) {
          this.id = id;
          this.username = username;
          this.roles = roles;
          this.jwtToken = jwtToken;
     }

     public UserInfoResponse(Long id, String username, List<String> roles, String jwtToken, String refreshToken) {
          this.id = id;
          this.username = username;
          this.roles = roles;
          this.jwtToken = jwtToken;
          this.refreshToken = refreshToken;
     }

     public UserInfoResponse(Long id, String username, List<String> roles) {
          this.id = id;
          this.username = username;
          this.roles = roles;
     }

     public Long getId() {
          return id;
     }

     public void setId(Long id) {
          this.id = id;
     }

     public String getJwtToken() {
          return jwtToken;
     }

     public void setJwtToken(String jwtToken) {
          this.jwtToken = jwtToken;
     }

     public String getRefreshToken() {
          return refreshToken;
     }

     public void setRefreshToken(String refreshToken) {
          this.refreshToken = refreshToken;
     }

     public String getUsername() {
          return username;
     }

     public void setUsername(String username) {
          this.username = username;
     }

     public List<String> getRoles() {
          return roles;
     }

     public void setRoles(List<String> roles) {
          this.roles = roles;
     }
 }

