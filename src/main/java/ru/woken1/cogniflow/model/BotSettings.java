package ru.woken1.cogniflow.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BotSettings {
    @Id
    private Long id;

    private String botToken;
    private String chatId;
    private boolean enabled;
}
