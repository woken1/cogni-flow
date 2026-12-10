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

    private String channelType;
    private String apiToken;
    private String recipientId;
    private String proxyHost;
    private Integer proxyPort;
    private boolean browserSoundEnabled;
    private boolean enabled;
}
