package ru.woken1.cogniflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.woken1.cogniflow.model.SubjectFolder;
import ru.woken1.cogniflow.model.Task;
import ru.woken1.cogniflow.repository.SubjectFolderRepository;
import ru.woken1.cogniflow.repository.TaskRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class TaskPlannerService {

    private final TaskRepository taskRepository;
    private final SubjectFolderRepository folderRepository;

    public Task createTask(Task task, Long folderId) {
        if (folderId != null) {
            folderRepository.findById(folderId).ifPresent(task::setFolder);
        }
        if (task.getScheduledDate() == null) {
            task.setScheduledDate(LocalDate.now());
        }
        if (task.getDeadline() == null) {
            task.setDeadline(task.getScheduledDate().plusDays(2));
        }
        return taskRepository.save(task);
    }

    public Task toggleComplete(Long taskId) {
        Task task = taskRepository.findById(taskId).orElseThrow();
        task.setCompleted(!task.isCompleted());
        return taskRepository.save(task);
    }

    public void rescheduleOverdueToTomorrow() {
        LocalDate today = LocalDate.now();
        List<Task> all = taskRepository.findAll();
        for (Task t : all) {
            if (!t.isCompleted() && t.getScheduledDate() != null && !t.getScheduledDate().isAfter(today)) {
                t.setScheduledDate(today.plusDays(1));
                t.setReminderSent(false);
                taskRepository.save(t);
            }
        }
    }

    public void splitTaskIntoMicroSteps(Long taskId) {
        Task original = taskRepository.findById(taskId).orElseThrow();
        int total = original.getEstimatedMinutes();
        if (total <= 30) {
            return;
        }

        int steps = Math.min(4, (int) Math.ceil(total / 30.0));
        int stepMinutes = Math.max(15, total / steps);
        LocalDate startDate = original.getScheduledDate() != null ? original.getScheduledDate() : LocalDate.now();

        for (int i = 1; i <= steps; i++) {
            Task subTask = Task.builder()
                    .title(original.getTitle() + " (Шаг " + i + "/" + steps + ")")
                    .description("Авто-дробление для защиты от прокрастинации")
                    .estimatedMinutes(stepMinutes)
                    .cognitiveLoad(Math.max(1, original.getCognitiveLoad() - 1))
                    .scheduledDate(startDate.plusDays(i - 1))
                    .deadline(original.getDeadline())
                    .folder(original.getFolder())
                    .build();
            taskRepository.save(subTask);
        }
        taskRepository.delete(original);
    }

    public Map<String, Object> getDailyLoadStats(LocalDate date) {
        List<Task> tasks = taskRepository.findAll().stream()
                .filter(t -> date.equals(t.getScheduledDate()) && !t.isCompleted())
                .toList();

        int totalMinutes = tasks.stream().mapToInt(Task::getEstimatedMinutes).sum();
        int totalLoad = tasks.stream().mapToInt(Task::getCognitiveLoad).sum();
        String status = totalLoad > 15 ? "Высокий риск выгорания" : (totalLoad > 9 ? "Оптимальная нагрузка" : "Легкий темп");

        return Map.of(
                "date", date.toString(),
                "totalMinutes", totalMinutes,
                "totalLoad", totalLoad,
                "maxLoad", 16,
                "status", status
        );
    }

    public void initDemoWorkspace() {
        taskRepository.deleteAll();
        folderRepository.deleteAll();

        SubjectFolder javaFolder = folderRepository.save(SubjectFolder.builder().name("Разработка на Java").color("#3b82f6").build());
        SubjectFolder dbFolder = folderRepository.save(SubjectFolder.builder().name("Базы данных и SQL").color("#10b981").build());
        SubjectFolder mathFolder = folderRepository.save(SubjectFolder.builder().name("Алгоритмы и структуры").color("#8b5cf6").build());

        LocalDate today = LocalDate.now();
        taskRepository.saveAll(List.of(
                Task.builder().title("Реализовать REST API и планировщик").description("Покрыть сервисы и проверить работу H2")
                        .estimatedMinutes(90).cognitiveLoad(5).scheduledDate(today).deadline(today.plusDays(2))
                        .reminderTime(LocalTime.now().plusMinutes(2)).folder(javaFolder).build(),
                Task.builder().title("Спроектировать ER-диаграмму").description("Нормализация до 3НФ")
                        .estimatedMinutes(45).cognitiveLoad(3).scheduledDate(today).deadline(today.plusDays(3))
                        .folder(dbFolder).build(),
                Task.builder().title("Разобрать красно-черные деревья").description("Подготовка к коллоквиуму")
                        .estimatedMinutes(60).cognitiveLoad(4).scheduledDate(today.plusDays(1)).deadline(today.plusDays(4))
                        .folder(mathFolder).build(),
                Task.builder().title("Подготовить презентацию к защите").description("5 слайдов с архитектурой")
                        .estimatedMinutes(50).cognitiveLoad(2).scheduledDate(today.plusDays(2)).deadline(today.plusDays(5))
                        .folder(javaFolder).build()
        ));
    }
}
