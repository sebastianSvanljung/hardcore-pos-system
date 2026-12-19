package com.hardcorepos.settings;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class SettingsController {

  record SettingsResponse(int maxQuantityPerLine) {}

  private final int maxQuantityPerLine;

  SettingsController (
    @Value("${orders.max-quantity-per-line}") int maxQuantityPerLine
  ) {
    this.maxQuantityPerLine = maxQuantityPerLine;
  }

  @GetMapping("/api/settings")
  SettingsResponse getSettings() {
    return new SettingsResponse(maxQuantityPerLine);
  }
}
