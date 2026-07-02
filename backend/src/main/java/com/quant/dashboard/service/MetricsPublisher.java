package com.quant.dashboard.service;

import com.quant.dashboard.model.DashboardFrame;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class MetricsPublisher {
  private final SimpMessagingTemplate messagingTemplate;
  private final DashboardFrameService frameService;

  public MetricsPublisher(SimpMessagingTemplate messagingTemplate, DashboardFrameService frameService) {
    this.messagingTemplate = messagingTemplate;
    this.frameService = frameService;
  }

  @Scheduled(fixedRate = 1_000, initialDelay = 1_500)
  public void publish() {
    DashboardFrame frame = frameService.snapshot();
    messagingTemplate.convertAndSend("/topic/metrics", frame);
  }
}
