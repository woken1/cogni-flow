package ru.woken1.cogniflow.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import ru.woken1.cogniflow.model.StudySlot;
import ru.woken1.cogniflow.model.Task;
import ru.woken1.cogniflow.repository.StudySlotRepository;
import ru.woken1.cogniflow.repository.TaskRepository;
import ru.woken1.cogniflow.service.BurnoutSafeSchedulerService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PlannerController {

    private final TaskRepository taskRepository;
    private final StudySlotRepository slotRepository;
    private final BurnoutSafeSchedulerService schedulerService;

    @GetMapping("/tasks")
    public List<Task> getTasks() {
        return taskRepository.findAll();
    }

    @PostMapping("/tasks")
    public Task createTask(@RequestBody Task task) {
        if (task.getDeadline() == null) {
            task.setDeadline(LocalDate.now().plusDays(5));
        }
        Task saved = taskRepository.save(task);
        schedulerService.rebuildSchedule();
        return saved;
    }

    @GetMapping("/schedule")
    public List<StudySlot> getSchedule() {
        return slotRepository.findAllByOrderByDateAscStartTimeAsc();
    }

    @PostMapping("/emergency/lost-days")
    public List<StudySlot> lostDays(@RequestParam(defaultValue = "2") int days) {
        schedulerService.reportLostDays(days);
        return slotRepository.findAllByOrderByDateAscStartTimeAsc();
    }

    @PostMapping("/energy")
    public Map<String, Object> updateEnergy(@RequestParam int level) {
        schedulerService.setEnergyLevel(level);
        return Map.of(
                "energyLevel", schedulerService.getEnergyLevel(),
                "schedule", slotRepository.findAllByOrderByDateAscStartTimeAsc()
        );
    }

    @PostMapping("/emergency/reset")
    public List<StudySlot> reset() {
        schedulerService.resetEmergency();
        return slotRepository.findAllByOrderByDateAscStartTimeAsc();
    }

    @PostMapping("/demo")
    public List<StudySlot> loadDemoData() {
        slotRepository.deleteAll();
        taskRepository.deleteAll();

        taskRepository.saveAll(List.of(
                Task.builder().title("Курсовая по Java: архитектура и код").totalMinutes(180).cognitiveLoad(5).deadline(LocalDate.now().plusDays(4)).build(),
                Task.builder().title("Лабораторная по базам данных (SQL)").totalMinutes(90).cognitiveLoad(4).deadline(LocalDate.now().plusDays(2)).build(),
                Task.builder().title("Подготовка презентации к защите").totalMinutes(60).cognitiveLoad(2).deadline(LocalDate.now().plusDays(5)).build(),
                Task.builder().title("Конспект лекции по алгоритмам").totalMinutes(75).cognitiveLoad(3).deadline(LocalDate.now().plusDays(3)).build()
        ));

        return schedulerService.rebuildSchedule();
    }
}
