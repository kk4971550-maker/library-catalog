package com.example.library.config;

import com.example.library.domain.Tier;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("library.loans")
public record LoanProperties(
    @Min(1) int basicLimit, @Min(1) int premiumLimit, @Min(1) int durationDays) {
  public int limit(Tier tier) {
    return switch (tier) {
      case BASIC -> basicLimit;
      case PREMIUM -> premiumLimit;
    };
  }
}
