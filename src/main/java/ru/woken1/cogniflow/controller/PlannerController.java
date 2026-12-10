package ru.woken1.cogniflow.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.woken1.cogniflow.model.BotSettings;
import ru.woken1.cogniflow.model.SubjectFolder;
import ru.woken1.cogniflow.model.Task;
import ru.woken1.cogniflow.repository.SubjectFolderRepository;
import ru.woken1.cogniflow.repository.TaskRepository;
import ru.woken1.cogniflow.service.NotificationService;
import ru.woken1.cogniflow.service.TaskPlannerService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PlannerController {

    private final TaskRepository taskRepository;
    private final SubjectFolderRepository folderRepository;
    private final TaskPlannerService plannerService;
    private final NotificationService notificationService;

    @GetMapping("/folders")
    public List<SubjectFolder> getFolders() {
        return folderRepository.findAll();
    }

    @PostMapping("/folders")
    public SubjectFolder createFolder(@RequestBody SubjectFolder folder) {
        if (folder.getColor() == null || folder.getColor().isBlank()) {
            folder.setColor("#4f46e5");
        }
        return folderRepository.save(folder);
    }

    @DeleteMapping("/folders/{id}")
    public void deleteFolder(@PathVariable Long id) {
        folderRepository.deleteById(id);
    }

    @GetMapping("/tasks")
    public List<Task> getTasks(@RequestParam(required = false) Long folderId) {
        if (folderId != null) {
            return taskRepository.findByFolderIdOrderByScheduledDateAsc(folderId);
        }
        return taskRepository.findAllByOrderByScheduledDateAscReminderTimeAsc();
    }

    @PostMapping("/tasks")
    public Task createTask(@RequestBody Task task, @RequestParam(required = false) Long folderId) {
        return plannerService.createTask(task, folderId);
    }

    @PatchMapping("/tasks/{id}/toggle")
    public Task toggleTask(@PathVariable Long id) {
        return plannerService.toggleComplete(id);
    }

    @PatchMapping("/tasks/{id}/move-today")
    public Task moveTaskToToday(@PathVariable Long id) {
        Task task = taskRepository.findById(id).orElseThrow();
        task.setScheduledDate(LocalDate.now());
        task.setReminderSent(false);
        return taskRepository.save(task);
    }

    @PostMapping("/tasks/{id}/split")
    public void splitTask(@PathVariable Long id) {
        plannerService.splitTaskIntoMicroSteps(id);
    }

    @DeleteMapping("/tasks/{id}")
    public void deleteTask(@PathVariable Long id) {
        taskRepository.deleteById(id);
    }

    @PostMapping("/tasks/postpone-today")
    public void postponeToday() {
        plannerService.rescheduleOverdueToTomorrow();
    }

    @GetMapping("/stats")
    public Map<String, Object> getStats(@RequestParam(required = false) String date) {
        LocalDate target = (date != null && !date.isBlank()) ? LocalDate.parse(date) : LocalDate.now();
        return plannerService.getDailyLoadStats(target);
    }

    @GetMapping("/notifications/settings")
    public BotSettings getNotificationSettings() {
        return notificationService.getSettings();
    }

    @PostMapping("/notifications/settings")
    public BotSettings saveNotificationSettings(@RequestBody BotSettings settings) {
        return notificationService.saveSettings(settings);
    }

    @PostMapping("/notifications/test")
    public Map<String, Object> testNotification() {
        String result = notificationService.sendNotification("CogniFlow: Тестовое уведомление доставлено!");
        return Map.of("success", result.startsWith("OK"), "message", result);
    }

    @GetMapping("/notifications/poll")
    public List<String> pollBrowserNotifications() {
        return notificationService.consumeBrowserAlerts();
    }

    @PostMapping("/demo")
    public void loadDemo() {
        plannerService.initDemoWorkspace();
    }
}
