package nvi.server.swcmessenger.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nvi.server.swcmessenger.models.ChatMessage;
import nvi.server.swcmessenger.services.ClientService;
import nvi.server.swcmessenger.services.MessageQueueService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuthWebSocketHandler extends TextWebSocketHandler {

    private final ClientService clientService;
    private final MessageQueueService messageQueueService;
    private final SessionRegistry sessionRegistry;
    private final ObjectMapper objectMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String token = getToken(session);
        String email = clientService.getEmailFromToken(token);
        if (email == null) {
            log.warn("Invalid token attempt: {}", token);
            session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Invalid token"));
            return;
        }
        sessionRegistry.put(email, session);
        session.getAttributes().put("email", email);
        log.info("WebSocket connected: {}, sessionId={}", email, session.getId());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String email = (String) session.getAttributes().get("email");
        if (email != null) {
            sessionRegistry.remove(email);
            log.info("WebSocket disconnected: {}, sessionId={}", email, session.getId());
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String email = (String) session.getAttributes().get("email");
        log.info("WebSocket message from {}: {}", email, message.getPayload());
        try {
            ChatMessage chatMessage = objectMapper.readValue(message.getPayload(), ChatMessage.class);
            chatMessage.setSender(email);
            messageQueueService.handleIncomingMessage(chatMessage);
        } catch (Exception e) {
            log.error("Error parsing WebSocket message from {}: {}", email, e.getMessage(), e);
            session.sendMessage(new TextMessage("{\"error\":\"Ошибка обработки сообщения\"}"));
        }
    }

    private String getToken(WebSocketSession session) {
        String uri = session.getUri().toString();
        if (uri.contains("token=")) {
            String token = uri.substring(uri.indexOf("token=") + 6);
            int amp = token.indexOf('&');
            if (amp != -1) token = token.substring(0, amp);
            return token;
        }
        return null;
    }

    @Scheduled(fixedRate = 30000)
    public void sendHeartbeat() {
        for (var entry : sessionRegistry.getAll().entrySet()) {
            WebSocketSession session = entry.getValue();
            if (session != null && session.isOpen()) {
                try {
                    session.sendMessage(new TextMessage("{\"type\":\"HEARTBEAT\",\"content\":\"ping\"}"));
                    log.debug("Heartbeat sent to: {}", entry.getKey());
                } catch (Exception e) {
                    log.warn("Heartbeat error for: {}", entry.getKey());
                    sessionRegistry.remove(entry.getKey());
                }
            }
        }
    }
}
