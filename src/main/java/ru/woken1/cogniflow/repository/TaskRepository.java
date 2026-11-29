package ru.woken1.cogniflow.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.woken1.cogniflow.model.Task;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByCompletedFalseOrderByDeadlineAsc();
}
