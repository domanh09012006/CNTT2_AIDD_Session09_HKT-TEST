package com.pawcare.controller;

import com.pawcare.config.ClinicClock;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class HealthController {
  private final ClinicClock clinicClock;

  public HealthController(ClinicClock clinicClock) {
    this.clinicClock = clinicClock;
  }

  @GetMapping("/health")
  public Map<String, Object> health() {
    return Map.of("ok", true, "today", clinicClock.todayIso());
  }
}
