package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class TrustedIssuerExpireTimeUnit extends OpenEnum {
  public static final TrustedIssuerExpireTimeUnit SECONDS = new TrustedIssuerExpireTimeUnit("seconds");
  public static final TrustedIssuerExpireTimeUnit MINUTES = new TrustedIssuerExpireTimeUnit("minutes");

  private TrustedIssuerExpireTimeUnit(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static TrustedIssuerExpireTimeUnit of(String value) {
    return value == null || value.isEmpty() ? null : new TrustedIssuerExpireTimeUnit(value);
  }
}
