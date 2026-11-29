package ru.woken1.cogniflow.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private int totalMinutes;
    private int completedMinutes;
    private int cognitiveLoad;
    private LocalDate deadline;
    private boolean completed;
}
