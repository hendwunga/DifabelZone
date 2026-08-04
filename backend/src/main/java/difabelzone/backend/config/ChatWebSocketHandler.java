package difabelzone.backend.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import difabelzone.backend.config.security.JwtUtils;
import difabelzone.backend.config.security.UserDetailsImpl;
import difabelzone.backend.config.security.UserDetailsServiceImpl;
import difabelzone.backend.dto.response.MessageDTO;
import difabelzone.backend.service.MessageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.Map;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);
    private final WebSocketSessionManager sessionManager;
    private final JwtUtils jwtUtils;
    private final UserDetailsServiceImpl userDetailsService;
    private final MessageService messageService;
    private final ObjectMapper objectMapper;

    public ChatWebSocketHandler(WebSocketSessionManager sessionManager, JwtUtils jwtUtils,
                                UserDetailsServiceImpl userDetailsService,
                                MessageService messageService, ObjectMapper objectMapper) {
        this.sessionManager = sessionManager;
        this.jwtUtils = jwtUtils;
        this.userDetailsService = userDetailsService;
        this.messageService = messageService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        try {
            Long userId = authenticate(session);
            if (userId != null) {
                session.getAttributes().put("userId", userId);
                sessionManager.addSession(userId, session);
                log.info("WS chat connected: user {}", userId);
            } else {
                session.close(CloseStatus.POLICY_VIOLATION);
            }
        } catch (Exception e) {
            log.warn("WS chat auth failed", e);
            try { session.close(CloseStatus.POLICY_VIOLATION); } catch (Exception ignored) {}
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            sessionManager.removeSession(userId, session);
            log.info("WS chat disconnected: user {}", userId);
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        if ("ping".equals(payload)) {
            session.sendMessage(new TextMessage("pong"));
            return;
        }

        Long senderId = (Long) session.getAttributes().get("userId");
        if (senderId == null) {
            session.sendMessage(new TextMessage(jsonError("not authenticated")));
            return;
        }

        try {
            JsonNode root = objectMapper.readTree(payload);
            String type = root.path("type").asText();
            if ("send".equals(type)) {
                String content = root.path("content").asText(null);
                if (content == null || content.isBlank()) {
                    session.sendMessage(new TextMessage(jsonError("content must not be blank")));
                    return;
                }
                Long receiverId = root.path("receiverId").asLong(-1);
                if (receiverId == null || receiverId <= 0) {
                    session.sendMessage(new TextMessage(jsonError("receiverId is required")));
                    return;
                }
                Long productId = root.path("productId").isMissingNode()
                        || root.path("productId").isNull() ? null : root.path("productId").asLong();
                MessageDTO dto = messageService.sendMessage(senderId, receiverId, productId, content);
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(
                        Map.of("type", "SENT", "message", dto))));
            } else {
                session.sendMessage(new TextMessage(jsonInfo("unsupported message type")));
            }
        } catch (Exception e) {
            log.warn("WS chat send failed", e);
            session.sendMessage(new TextMessage(jsonError(e.getMessage())));
        }
    }

    private String jsonError(String message) {
        return "{\"type\":\"error\",\"message\":\"" + sanitize(message) + "\"}";
    }

    private String jsonInfo(String message) {
        return "{\"type\":\"info\",\"message\":\"" + sanitize(message) + "\"}";
    }

    private String sanitize(String value) {
        return value == null ? "" : value.replace("\"", "'");
    }

    private Long authenticate(WebSocketSession session) {
        URI uri = session.getUri();
        if (uri == null) return null;
        String query = uri.getQuery();
        if (query == null) return null;
        for (String param : query.split("&")) {
            String[] pair = param.split("=", 2);
            if (pair.length == 2 && "token".equals(pair[0])) {
                String jwt = pair[1];
                if (jwtUtils.validateJwtToken(jwt)) {
                    String username = jwtUtils.getUserNameFromJwtToken(jwt);
                    var userDetails = userDetailsService.loadUserByUsername(username);
                    if (userDetails instanceof UserDetailsImpl impl) {
                        return impl.getId();
                    }
                }
            }
        }
        return null;
    }
}
