package ru.woken1.cogniflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.woken1.cogniflow.model.BotSettings;
import ru.woken1.cogniflow.model.Task;
import ru.woken1.cogniflow.repository.BotSettingsRepository;
import ru.woken1.cogniflow.repository.TaskRepository;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final BotSettingsRepository settingsRepository;
    private final TaskRepository taskRepository;

    public BotSettings getSettings() {
        return settingsRepository.findById(1L)
                .orElse(BotSettings.builder()
                        .id(1L)
                        .vkToken("")
                        .vkUserId("")
                        .vkEnabled(false)
                        .tgToken("")
                        .tgChatId("")
                        .tgEnabled(false)
                        .build());
    }

    public BotSettings saveSettings(BotSettings incoming) {
        incoming.setId(1L);
        return settingsRepository.save(incoming);
    }

    public String testChannel(String channel) {
        BotSettings s = getSettings();
        String text = "CogniFlow: Тестовое сообщение успешно отправлено!";
        if ("VK".equalsIgnoreCase(channel)) {
            return sendToVk(s, text);
        }
        return sendToTelegram(s, text);
    }

    public void sendToAllEnabled(String text) {
        BotSettings s = getSettings();
        if (s.isVkEnabled()) {
            sendToVk(s, text);
        }
        if (s.isTgEnabled()) {
            sendToTelegram(s, text);
        }
    }

    private String sendToVk(BotSettings s, String text) {
        if (s.getVkToken() == null || s.getVkToken().isBlank() || s.getVkUserId() == null || s.getVkUserId().isBlank()) {
            return "Заполните ключ сообщества и User ID";
        }
        try {
            int randomId = ThreadLocalRandom.current().nextInt(1, Integer.MAX_VALUE);
            String body = "user_id=" + URLEncoder.encode(s.getVkUserId().trim(), StandardCharsets.UTF_8)
                    + "&message=" + URLEncoder.encode(text, StandardCharsets.UTF_8)
                    + "&random_id=" + randomId
                    + "&access_token=" + URLEncoder.encode(s.getVkToken().trim(), StandardCharsets.UTF_8)
                    + "&v=5.199";

            String vkHost = String.join(".", "https://api", "vk", "com");
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(vkHost + "/method/messages.send"))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200 && !response.body().contains("\"error\"")) {
                return "OK";
            }
            return "Ошибка ВК: " + response.body();
        } catch (Exception e) {
            return "Ошибка соединения с ВК: " + e.getMessage();
        }
    }

    private String sendToTelegram(BotSettings s, String text) {
        if (s.getTgToken() == null || s.getTgToken().isBlank() || s.getTgChatId() == null || s.getTgChatId().isBlank()) {
            return "Заполните токен бота и Chat ID";
        }
        try {
            String tgHost = String.join(".", "https://api", "telegram", "org");
            String url = tgHost + "/bot" + s.getTgToken().trim() + "/sendMessage";
            String safeText = text.replace("\"", "\\\"").replace("\n", "\\n");
            String jsonBody = "{\"chat_id\":\"" + s.getTgChatId().trim() + "\",\"text\":\"" + safeText + "\"}";

            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                return "OK";
            }
            return "Ошибка Telegram (" + response.statusCode() + "): " + response.body();
        } catch (Exception e) {
            return "Ошибка соединения с Telegram: " + e.getMessage();
        }
    }

    @Scheduled(fixedRate = 15000)
    public void checkAndSendReminders() {
        LocalDate today = LocalDate.now();
        LocalTime now = LocalTime.now();

        List<Task> dueTasks = taskRepository.findByScheduledDateAndCompletedFalseAndReminderSentFalse(today);
        for (Task task : dueTasks) {
            if (task.getReminderTime() != null && !now.isBefore(task.getReminderTime())) {
                String folderName = task.getFolder() != null ? task.getFolder().getName() : "Общее";
                String message = "CogniFlow Напоминание\n"
                        + "Предмет: " + folderName + "\n"
                        + "Задача: " + task.getTitle() + "\n"
                        + "Время: " + task.getEstimatedMinutes() + " мин (сложность " + task.getCognitiveLoad() + "/5)";

                sendToAllEnabled(message);
                task.setReminderSent(true);
                taskRepository.save(task);
            }
        }
    }
}
