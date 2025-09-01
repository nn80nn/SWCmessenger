package nvi.server.swcmessenger.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nvi.server.swcmessenger.databases.ChatMessageRepository;
import nvi.server.swcmessenger.models.ChatMessage;
import nvi.server.swcmessenger.websocket.SessionRegistry;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import jakarta.annotation.PreDestroy;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class MessageQueueService {

    private final SessionRegistry sessionRegistry;
    private final ChatMessageRepository chatMessageRepository;
    private final ObjectMapper objectMapper;
    private final Map<String, Queue<ChatMessage>> messageQueues = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public void handleIncomingMessage(ChatMessage message) {
        try {
            ChatMessage savedMessage = chatMessageRepository.save(message);
            String recipient = message.getGetter();
            log.info("Message received for: {} from: {}", recipient, message.getSender());

            WebSocketSession session = sessionRegistry.get(recipient);
            log.debug("Recipient session: {}", session != null ? "active" : "not found");

            if (session != null && session.isOpen()) {
                try {
                    String json = objectMapper.writeValueAsString(savedMessage);
                    session.sendMessage(new TextMessage(json));
                    savedMessage.setStatus(ChatMessage.MessageStatus.DELIVERED);
                    chatMessageRepository.save(savedMessage);
                    log.info("Message delivered to online user: {}", recipient);
                } catch (Exception e) {
                    log.error("Error sending message to online user: {}", e.getMessage(), e);
                }
            } else {
                log.info("Recipient offline, queuing message for: {}", recipient);
                messageQueues.computeIfAbsent(recipient, k -> new ConcurrentLinkedQueue<>()).add(savedMessage);
                waitForUserOnlineAndSend(recipient);
            }
        } catch (Exception e) {
            log.error("Error handling incoming message: {}", e.getMessage(), e);
        }
    }

    private void waitForUserOnlineAndSend(String recipient) {
        executor.submit(() -> {
            log.info("Waiting for user to come online: {}", recipient);
            while (true) {
                try {
                    WebSocketSession session = sessionRegistry.get(recipient);
                    if (session != null && session.isOpen()) {
                        Queue<ChatMessage> queue = messageQueues.get(recipient);
                        if (queue != null) {
                            ChatMessage msg;
                            while ((msg = queue.poll()) != null) {
                                try {
                                    String json = objectMapper.writeValueAsString(msg);
                                    session.sendMessage(new TextMessage(json));
                                    msg.setStatus(ChatMessage.MessageStatus.DELIVERED);
                                    chatMessageRepository.save(msg);
                                    log.info("Queued message delivered to user: {}", recipient);
                                } catch (Exception e) {
                                    log.error("Error delivering queued message: {}", e.getMessage(), e);
                                }
                            }
                        }
                        break;
                    }
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    log.info("Message queue waiting interrupted for user: {}", recipient);
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    log.error("Error in message queue waiting: {}", e.getMessage(), e);
                    break;
                }
            }
        });
    }

    @PreDestroy
    public void shutdown() {
        log.info("Shutting down MessageQueueService executor");
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
