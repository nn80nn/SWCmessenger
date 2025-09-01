package nvi.server.swcmessenger.models;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Email(message = "Неверный формат email отправителя")
    @NotBlank(message = "Отправитель не может быть пустым")
    private String sender;
    
    @NotBlank(message = "Содержимое сообщения не может быть пустым")
    @Size(max = 1000, message = "Сообщение не может превышать 1000 символов")
    private String content;
    
    @Email(message = "Неверный формат email получателя")
    @NotBlank(message = "Получатель не может быть пустым")
    private String getter;
    
    private LocalDateTime timestamp = LocalDateTime.now();
    
    @NotNull(message = "Тип сообщения обязателен")
    @Enumerated(EnumType.STRING)
    private MessageType type;
    
    @Enumerated(EnumType.STRING)
    private MessageStatus status = MessageStatus.SENT;

    public enum MessageType {
        CHAT, JOIN, LEAVE
    }
    
    public enum MessageStatus {
        SENT, DELIVERED, READ
    }
}
