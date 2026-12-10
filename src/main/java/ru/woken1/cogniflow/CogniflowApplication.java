package ru.woken1.cogniflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.util.TimeZone;

@SpringBootApplication
@EnableScheduling
public class CogniflowApplication {
    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Moscow"));
        System.setProperty("java.net.preferIPv4Stack", "true");
        SpringApplication.run(CogniflowApplication.class, args);
    }
}
