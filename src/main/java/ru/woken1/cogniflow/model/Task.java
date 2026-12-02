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
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private String description;
    private int estimatedMinutes;
    private int cognitiveLoad;
    private LocalDate scheduledDate;
    private LocalDate deadline;
    private LocalTime reminderTime;
    private boolean reminderSent;
    private boolean completed;

    @ManyToOne
    private SubjectFolder folder;
}
