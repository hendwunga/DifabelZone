package difabelzone.backend.config;

import difabelzone.backend.config.security.AuthEntryPointJwt;
import difabelzone.backend.config.security.AuthTokenFilter;
import difabelzone.backend.config.security.JwtUtils;
import difabelzone.backend.config.security.UserDetailsServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;


@Configuration
@EnableWebSecurity
public class SecurityConfig {

     private final UserDetailsServiceImpl userDetailsService;
     private final AuthEntryPointJwt unauthorizedHandler;
     private final JwtUtils jwtUtils;

     public SecurityConfig(UserDetailsServiceImpl userDetailsService, AuthEntryPointJwt unauthorizedHandler,
                           JwtUtils jwtUtils) {
          this.userDetailsService = userDetailsService;
          this.unauthorizedHandler = unauthorizedHandler;
          this.jwtUtils = jwtUtils;
     }

     @Bean
     public org.springframework.web.filter.CommonsRequestLoggingFilter logFilter() {
         org.springframework.web.filter.CommonsRequestLoggingFilter filter = new org.springframework.web.filter.CommonsRequestLoggingFilter();
         filter.setIncludeQueryString(true);
         filter.setIncludePayload(true);
         filter.setMaxPayloadLength(10000);
         filter.setIncludeHeaders(true);
         filter.setAfterMessagePrefix("REQUEST: ");
         return filter;
     }

     @Bean
     public AuthTokenFilter authenticationJwtTokenFilter() {
          return new AuthTokenFilter(jwtUtils, userDetailsService);
     }


     @Bean
     public DaoAuthenticationProvider authenticationProvider() {
          DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();

          authProvider.setUserDetailsService(userDetailsService);
          authProvider.setPasswordEncoder(passwordEncoder());

          return authProvider;
     }


     @Bean
     public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
          return authConfig.getAuthenticationManager();
     }

     @Bean
     public PasswordEncoder passwordEncoder() {
          return new BCryptPasswordEncoder();
     }



     @Bean
     public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
           http.csrf(csrf -> csrf.disable())
                   .exceptionHandling(exception -> exception.authenticationEntryPoint(unauthorizedHandler))
                   .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .authorizeHttpRequests(auth ->
                             auth.requestMatchers("/auth/**").permitAll()
                                    .requestMatchers("/ws/**").permitAll()
                                    .requestMatchers("/api-docs/**").permitAll()
                                    .requestMatchers("/swagger-ui/**").permitAll()
                                    .requestMatchers("/h2-console/**").permitAll()
                                    .requestMatchers(HttpMethod.GET, "/public/**").permitAll()
                                    .requestMatchers(HttpMethod.POST, "/public/payments/midtrans/notification").permitAll()
                                    .requestMatchers("/public/**").hasRole("ADMIN")
                                    .requestMatchers("/admin/**").hasRole("ADMIN")
                                    .requestMatchers("/images/**").permitAll()
                                    .requestMatchers("/error").permitAll()
                                    .requestMatchers(HttpMethod.GET, "/users/**").authenticated()
                                    .requestMatchers(HttpMethod.POST, "/users/**").authenticated()
                                    .anyRequest().authenticated()
                   );

           http.authenticationProvider(authenticationProvider());

           http.addFilterBefore(authenticationJwtTokenFilter(), UsernamePasswordAuthenticationFilter.class);

           http.headers(headers -> headers
               .xssProtection(xss -> xss.headerValue(org.springframework.security.web.header.writers.XXssProtectionHeaderWriter.HeaderValue.ENABLED))
               .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'"))
               .referrerPolicy(referrer -> referrer.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
               .frameOptions(frame -> frame.sameOrigin())
           );

           return http.build();
     }

     @Bean
     public WebSecurityCustomizer webSecurityCustomizer() {
          return (web -> web.ignoring().requestMatchers("/v2/api-docs",
                  "/configuration/ui",
                  "/swagger-resources/**",
                  "/configuration/security",
                  "/swagger-ui.html",
                  "/webjars/**"));
     }

}