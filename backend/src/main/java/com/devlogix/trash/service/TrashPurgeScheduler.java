package com.devlogix.trash.service;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@RequiredArgsConstructor
@ConditionalOnProperty(name = "devlogix.trash.purge-enabled", havingValue = "true", matchIfMissing = true)
public class TrashPurgeScheduler {
    private final TrashService service;

    @Scheduled(fixedDelayString = "${devlogix.trash.purge-interval-ms:3600000}")
    public void purgeExpired() {
        service.purgeExpired();
    }
}
