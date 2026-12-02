package ru.woken1.cogniflow.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.woken1.cogniflow.model.BotSettings;

public interface BotSettingsRepository extends JpaRepository<BotSettings, Long> {
}
