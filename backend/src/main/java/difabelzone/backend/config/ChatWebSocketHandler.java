package difabelzone.backend.config;

import difabelzone.backend.config.security.JwtUtils;
import difabelzone.backend.config.security.UserDetailsImpl;
import difabelzone.backend.config.security.UserDetailsServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);
    private final WebSocketSessionManager sessionManager;
    private final JwtUtils jwtUtils;
    private final UserDetailsServiceImpl userDetailsService;

    public ChatWebSocketHandler(WebSocketSessionManager sessionManager, JwtUtils jwtUtils,
                                UserDetailsServiceImpl userDetailsService) {
        this.sessionManager = sessionManager;
        this.jwtUtils = jwtUtils;
        this.userDetailsService = userDetailsService;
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
        session.sendMessage(new TextMessage("{\"type\":\"info\",\"message\":\"Chat via WebSocket: use REST API for sending\"}"));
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
