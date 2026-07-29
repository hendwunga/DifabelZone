package difabelzone.backend.config.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class AuthEntryPointJwt implements AuthenticationEntryPoint {

     private static final Logger logger = LoggerFactory.getLogger(AuthEntryPointJwt.class);

     @Override
     public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
             throws IOException, ServletException {
          logger.error("Unauthorized error: {}", authException.getMessage());

          response.setContentType(MediaType.APPLICATION_JSON_VALUE);
          response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

          final Map<String, Object> body = new LinkedHashMap<>();
          body.put("status", HttpServletResponse.SC_UNAUTHORIZED);
          body.put("error", "Unauthorized");
          body.put("message", authException.getMessage());
          body.put("path", request.getServletPath());
          body.put("timestamp", LocalDateTime.now().toString());

          ObjectMapper mapper = new ObjectMapper();
          mapper.registerModule(new JavaTimeModule());
          mapper.writeValue(response.getOutputStream(), body);
     }

}

