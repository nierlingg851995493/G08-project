package edu.campus.shuxun.config;

import edu.campus.shuxun.service.CirculationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReservationExpiryJob {
  private final CirculationService service;

  @Scheduled(
      fixedDelayString = "${app.expiry-delay-ms:60000}",
      initialDelayString = "${app.expiry-initial-delay-ms:60000}")
  public void expire() {
    for (Long id : service.expired()) {
      try {
        service.expire(id);
      } catch (Exception e) {
        log.warn("Expiry retry needed reservation={} type={}", id, e.getClass().getSimpleName());
      }
    }
  }
}
