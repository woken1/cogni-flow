package ru.woken1.cogniflow.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudySlot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Task task;

    private LocalDate date;
    private LocalTime startTime;
    private int durationMinutes;
    private boolean done;
    private String energyAdvice;
}
