package ru.woken1.cogniflow.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.woken1.cogniflow.model.StudySlot;
import ru.woken1.cogniflow.model.Task;
import ru.woken1.cogniflow.repository.StudySlotRepository;
import ru.woken1.cogniflow.repository.TaskRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BurnoutSafeSchedulerService {

    private final TaskRepository taskRepository;
    private final StudySlotRepository slotRepository;

    private int currentEnergyLevel = 4;
    private LocalDate blockedUntilDate = null;

    public void setEnergyLevel(int level) {
        this.currentEnergyLevel = Math.max(1, Math.min(5, level));
        rebuildSchedule();
    }

    public int getEnergyLevel() {
        return currentEnergyLevel;
    }

    public void reportLostDays(int days) {
        this.blockedUntilDate = LocalDate.now().plusDays(days);
        rebuildSchedule();
    }

    public void resetEmergency() {
        this.blockedUntilDate = null;
        this.currentEnergyLevel = 4;
        rebuildSchedule();
    }

    @Transactional
    public List<StudySlot> rebuildSchedule() {
        LocalDate startDate = (blockedUntilDate != null && blockedUntilDate.isAfter(LocalDate.now()))
                ? blockedUntilDate
                : LocalDate.now();

        slotRepository.deleteByDoneFalseAndDateGreaterThanEqual(LocalDate.now());

        List<Task> activeTasks = taskRepository.findByCompletedFalseOrderByDeadlineAsc();
        if (activeTasks.isEmpty()) {
            return Collections.emptyList();
        }

        activeTasks.sort(Comparator.comparingDouble(this::calculatePriorityScore).reversed());

        int maxDailyLoadPoints = currentEnergyLevel * 4;
        int maxDailyMinutes = currentEnergyLevel * 60;

        Map<LocalDate, Integer> dailyMinutesUsed = new HashMap<>();
        Map<LocalDate, Integer> dailyLoadUsed = new HashMap<>();
        List<StudySlot> generatedSlots = new ArrayList<>();

        for (Task task : activeTasks) {
            int remainingMinutes = task.getTotalMinutes() - task.getCompletedMinutes();
            LocalDate cursorDate = startDate;

            while (remainingMinutes > 0) {
                int usedMin = dailyMinutesUsed.getOrDefault(cursorDate, 0);
                int usedLoad = dailyLoadUsed.getOrDefault(cursorDate, 0);

                if (usedMin >= maxDailyMinutes || usedLoad + task.getCognitiveLoad() > maxDailyLoadPoints) {
                    cursorDate = cursorDate.plusDays(1);
                    continue;
                }

                int chunk = Math.min(remainingMinutes, task.getCognitiveLoad() >= 4 ? 25 : 45);
                LocalTime slotStart = calculateOptimalTimeOfDay(usedMin, task.getCognitiveLoad());
                String advice = buildAdvice(task, cursorDate);

                StudySlot slot = StudySlot.builder()
                        .task(task)
                        .date(cursorDate)
                        .startTime(slotStart)
                        .durationMinutes(chunk)
                        .done(false)
                        .energyAdvice(advice)
                        .build();

                generatedSlots.add(slot);
                remainingMinutes -= chunk;
                dailyMinutesUsed.put(cursorDate, usedMin + chunk + 10);
                dailyLoadUsed.put(cursorDate, usedLoad + task.getCognitiveLoad());
            }
        }

        return slotRepository.saveAll(generatedSlots);
    }

    private double calculatePriorityScore(Task task) {
        long daysLeft = Math.max(1, ChronoUnit.DAYS.between(LocalDate.now(), task.getDeadline()));
        double urgency = 100.0 / daysLeft;
        return urgency + (task.getCognitiveLoad() * 5.0);
    }

    private LocalTime calculateOptimalTimeOfDay(int alreadyScheduledMinutes, int cognitiveLoad) {
        int baseHour = (cognitiveLoad >= 4) ? 10 : 14;
        return LocalTime.of(baseHour, 0).plusMinutes(alreadyScheduledMinutes);
    }

    private String buildAdvice(Task task, LocalDate scheduledDate) {
        if (scheduledDate.isAfter(task.getDeadline())) {
            return "Риск срыва дедлайна! Срочно упростите задачу или поднимите ресурс.";
        }
        if (task.getCognitiveLoad() >= 4) {
            return "Высокая нагрузка: 25 мин фокуса + 10 мин отдыха без телефона.";
        }
        return "Комфортный темп: задача вписывается в ваш баланс энергии.";
    }
}
