package ru.woken1.cogniflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.woken1.cogniflow.model.BotSettings;
import ru.woken1.cogniflow.model.Task;
import ru.woken1.cogniflow.repository.BotSettingsRepository;
import ru.woken1.cogniflow.repository.TaskRepository;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TelegramNotificationService {

    private final BotSettingsRepository settingsRepository;
    private final TaskRepository taskRepository;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public BotSettings getSettings() {
        return settingsRepository.findById(1L)
                .orElse(BotSettings.builder().id(1L).botToken("").chatId("").enabled(false).build());
    }

    public BotSettings saveSettings(BotSettings incoming) {
        incoming.setId(1L);
        return settingsRepository.save(incoming);
    }

    public String sendMessageWithDetails(String text) {
        BotSettings settings = getSettings();
        if (!settings.isEnabled()) {
            return "Включите галочку активации уведомлений";
        }
        if (settings.getBotToken() == null || settings.getBotToken().isBlank()
                || settings.getChatId() == null || settings.getChatId().isBlank()) {
            return "Заполните Bot Token и Chat ID";
        }
        try {
            String host = "https://" + "api.telegram.org";
            String url = host + "/bot" + settings.getBotToken().trim() + "/sendMessage";
            String safeText = text.replace("\"", "\\\"").replace("\n", "\\n");
            String jsonBody = "{\"chat_id\":\"" + settings.getChatId().trim() + "\",\"text\":\"" + safeText + "\"}";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                return "OK";
            }
            return "Ошибка Telegram (" + response.statusCode() + "): " + response.body();
        } catch (Exception e) {
            return "Ошибка соединения: " + e.getMessage();
        }
    }

    @Scheduled(fixedRate = 30000)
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

                if ("OK".equals(sendMessageWithDetails(message))) {
                    task.setReminderSent(true);
                    taskRepository.save(task);
                }
            }
        }
    }
}
