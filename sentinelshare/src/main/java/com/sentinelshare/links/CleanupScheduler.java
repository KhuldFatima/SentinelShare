package com.sentinelshare.links;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CleanupScheduler {

    private final LinkService linkService;

    public CleanupScheduler(LinkService linkService) {
        this.linkService = linkService;
    }

    @Scheduled(fixedRate = 60000) // every 60 seconds
    public void wipeFinishedFiles() {
        linkService.cleanup();
    }
}