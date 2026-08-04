package difabelzone.backend.controller;


import difabelzone.backend.entity.AppRole;
import difabelzone.backend.entity.Role;
import difabelzone.backend.entity.User;
import difabelzone.backend.repository.RoleRepository;
import difabelzone.backend.repository.UserRepository;
import difabelzone.backend.config.security.FailedLoginTracker;
import difabelzone.backend.config.security.JwtUtils;
import difabelzone.backend.dto.request.LoginRequest;
import difabelzone.backend.dto.request.SignupRequest;
import difabelzone.backend.dto.response.MessageResponse;
import difabelzone.backend.dto.response.UserInfoResponse;
import difabelzone.backend.config.security.UserDetailsImpl;
import difabelzone.backend.entity.RefreshToken;
import difabelzone.backend.exception.ErrorResponse;
import difabelzone.backend.service.CaptchaService;
import difabelzone.backend.service.OtpVerificationService;
import difabelzone.backend.service.RefreshTokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("auth")
@Tag(name = "Authentication", description = "User registration, login, and logout")
public class AuthController {

      private final JwtUtils jwtUtils;
      private final AuthenticationManager authenticationManager;
      private final UserRepository userRepository;
      private final RoleRepository roleRepository;
      private final PasswordEncoder encoder;
      private final RefreshTokenService refreshTokenService;
      private final FailedLoginTracker failedLoginTracker;
      private final CaptchaService captchaService;
      private final OtpVerificationService otpVerificationService;

      public AuthController(JwtUtils jwtUtils, AuthenticationManager authenticationManager,
                            UserRepository userRepository, RoleRepository roleRepository,
                            PasswordEncoder encoder, RefreshTokenService refreshTokenService,
                            FailedLoginTracker failedLoginTracker, CaptchaService captchaService,
                            OtpVerificationService otpVerificationService) {
            this.jwtUtils = jwtUtils;
            this.authenticationManager = authenticationManager;
            this.userRepository = userRepository;
            this.roleRepository = roleRepository;
            this.encoder = encoder;
            this.refreshTokenService = refreshTokenService;
            this.failedLoginTracker = failedLoginTracker;
            this.captchaService = captchaService;
            this.otpVerificationService = otpVerificationService;
      }

      @Operation(summary = "User login", description = "Authenticate with username and password. Returns JWT in HttpOnly cookie.")
       @PostMapping("/signin")
       public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {

            if (failedLoginTracker.isCaptchaRequired(loginRequest.username())) {
                if (!captchaService.verifyToken(loginRequest.captchaToken())) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(new ErrorResponse(
                                    HttpStatus.BAD_REQUEST.value(),
                                    "Bad Request",
                                    "Captcha verification failed. Please complete the captcha.",
                                    "/api/v1/auth/signin",
                                    java.time.LocalDateTime.now().toString()));
                }
            }

            Authentication authentication;
            try {
                 authentication = authenticationManager
                         .authenticate(new UsernamePasswordAuthenticationToken(loginRequest.username(), loginRequest.password()));
            } catch (DisabledException exception) {
                 return ResponseEntity.status(HttpStatus.FORBIDDEN)
                         .body(new ErrorResponse(
                                 HttpStatus.FORBIDDEN.value(),
                                 "Email Not Verified",
                                 "Please verify your email address first. Check your inbox for the OTP or request a new one.",
                                 "/api/v1/auth/signin",
                                 java.time.LocalDateTime.now().toString()));
            } catch (AuthenticationException exception) {
                failedLoginTracker.recordFailed(loginRequest.username());
                 return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                         .body(new ErrorResponse(
                                 HttpStatus.UNAUTHORIZED.value(),
                                 "Unauthorized",
                                 "Bad credentials",
                                 "/api/v1/auth/signin",
                                 java.time.LocalDateTime.now().toString()));
            }

            failedLoginTracker.reset(loginRequest.username());

            SecurityContextHolder.getContext().setAuthentication(authentication);

           UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

           String jwt = jwtUtils.generateTokenFromUsername(userDetails.getUsername());
           ResponseCookie jwtCookie = jwtUtils.generateJwtCookie(userDetails);

           RefreshToken refreshToken = refreshTokenService.createRefreshToken(userDetails.getId());
           ResponseCookie refreshCookie = jwtUtils.generateRefreshTokenCookie(refreshToken.getToken());

           List<String> roles = userDetails.getAuthorities().stream()
                   .map(item -> item.getAuthority())
                   .collect(Collectors.toList());

           UserInfoResponse response = new UserInfoResponse(userDetails.getId(),
                   userDetails.getUsername(), roles, jwt, refreshToken.getToken());

           return ResponseEntity.ok()
                   .header(HttpHeaders.SET_COOKIE, jwtCookie.toString())
                   .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                   .body(response);
     }


     @Operation(summary = "Register new user")
     @PostMapping("/signup")
     public ResponseEntity<?> registerUser(@Valid @RequestBody SignupRequest signUpRequest) {
          if (userRepository.existsByUserName(signUpRequest.getUsername())) {
               return ResponseEntity.badRequest().body(new MessageResponse("Error: Username is already taken!"));
          }

          if (userRepository.existsByEmail(signUpRequest.getEmail())) {
               return ResponseEntity.badRequest().body(new MessageResponse("Error: Email is already in use!"));
          }

          // Create new user's account
          User user = new User(signUpRequest.getUsername(),
                  signUpRequest.getEmail(),
                  encoder.encode(signUpRequest.getPassword()));

          Set<String> strRoles = signUpRequest.getRole();
          Set<Role> roles = new HashSet<>();

          if (strRoles == null) {
               Role userRole = roleRepository.findByRoleName(AppRole.ROLE_USER)
                       .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
               roles.add(userRole);
          } else {
               strRoles.forEach(role -> {
                    switch (role) {
                         case "admin":
                              Role adminRole = roleRepository.findByRoleName(AppRole.ROLE_ADMIN)
                                      .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
                              roles.add(adminRole);

                              break;
                         case "seller":
                              Role modRole = roleRepository.findByRoleName(AppRole.ROLE_SELLER)
                                      .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
                              roles.add(modRole);

                              break;
                         default:
                              Role userRole = roleRepository.findByRoleName(AppRole.ROLE_USER)
                                      .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
                              roles.add(userRole);
                    }
               });
          }

          user.setRoles(roles);
          user.setEmailVerified(false);
          userRepository.save(user);

          otpVerificationService.sendOtp(user.getEmail());

          return ResponseEntity.ok(new MessageResponse(
                  "User registered successfully! Please verify your email with the OTP sent to your inbox."));
     }

     @Operation(summary = "Get current authenticated username")
     @GetMapping("/username")
     public String currentUserName(Authentication authentication){
          if (authentication != null)
               return authentication.getName();
          else
               return "";
     }
     @Operation(summary = "Get current user details with roles")
     @GetMapping("/user")
     public ResponseEntity<?> getUserDetails(Authentication authentication){
          if (authentication == null || !authentication.isAuthenticated() || authentication.getPrincipal().equals("anonymousUser")) {
               return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                       .body(null);
          }
          UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

          List<String> roles = userDetails.getAuthorities().stream()
                  .map(item -> item.getAuthority())
                  .collect(Collectors.toList());

          UserInfoResponse response = new UserInfoResponse(userDetails.getId(),
                  userDetails.getUsername(), roles);

          return ResponseEntity.ok().body(response);
     }
      @Operation(summary = "Logout and blacklist JWT token, revoke refresh token")
      @PostMapping("/signout")
      public ResponseEntity<?> signoutUser(jakarta.servlet.http.HttpServletRequest httpRequest){
           String jwt = jwtUtils.getJwtFromCookies(httpRequest);
           if (jwt != null) {
                jwtUtils.blacklistToken(jwt);
           }
           String refreshTokenStr = jwtUtils.getRefreshTokenFromCookies(httpRequest);
           if (refreshTokenStr != null) {
                refreshTokenService.findByToken(refreshTokenStr)
                        .ifPresent(rt -> refreshTokenService.revokeAllUserTokens(rt.getUser().getUserId()));
           }
           ResponseCookie jwtCookie = jwtUtils.getCleanJwtCookie();
           ResponseCookie refreshCookie = jwtUtils.getCleanRefreshTokenCookie();
           return ResponseEntity.ok()
                   .header(HttpHeaders.SET_COOKIE, jwtCookie.toString())
                   .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                   .body(new MessageResponse("You've been signed out!"));
      }

      @Operation(summary = "Refresh JWT token using refresh token")
      @PostMapping("/refresh")
      public ResponseEntity<?> refreshToken(jakarta.servlet.http.HttpServletRequest httpRequest) {
           String refreshTokenStr = jwtUtils.getRefreshTokenFromCookies(httpRequest);
           if (refreshTokenStr == null) {
               refreshTokenStr = httpRequest.getHeader("X-Refresh-Token");
           }
           if (refreshTokenStr == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new MessageResponse("Refresh token not found"));
           }

           try {
                RefreshToken refreshToken = refreshTokenService.findByToken(refreshTokenStr)
                        .orElseThrow(() -> new RuntimeException("Refresh token not found in database"));

                refreshTokenService.verifyExpiration(refreshToken);

                UserDetailsImpl userDetails = UserDetailsImpl.build(refreshToken.getUser());
                String jwt = jwtUtils.generateTokenFromUsername(userDetails.getUsername());
                ResponseCookie jwtCookie = jwtUtils.generateJwtCookie(userDetails);

                RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(userDetails.getId());
                ResponseCookie refreshCookie = jwtUtils.generateRefreshTokenCookie(newRefreshToken.getToken());

                List<String> roles = userDetails.getAuthorities().stream()
                        .map(item -> item.getAuthority())
                        .collect(Collectors.toList());

                UserInfoResponse response = new UserInfoResponse(userDetails.getId(),
                        userDetails.getUsername(), roles, jwt, newRefreshToken.getToken());

                return ResponseEntity.ok()
                        .header(HttpHeaders.SET_COOKIE, jwtCookie.toString())
                        .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                        .body(response);
           } catch (RuntimeException e) {
                ResponseCookie cleanRefresh = jwtUtils.getCleanRefreshTokenCookie();
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .header(HttpHeaders.SET_COOKIE, cleanRefresh.toString())
                        .body(new MessageResponse(e.getMessage()));
           }
      }

}
