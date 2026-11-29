package ru.woken1.cogniflow.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.woken1.cogniflow.model.StudySlot;
import java.time.LocalDate;
import java.util.List;

public interface StudySlotRepository extends JpaRepository<StudySlot, Long> {
    List<StudySlot> findAllByOrderByDateAscStartTimeAsc();
    void deleteByDoneFalseAndDateGreaterThanEqual(LocalDate date);
}
