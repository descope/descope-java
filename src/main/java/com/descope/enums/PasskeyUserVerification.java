package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class PasskeyUserVerification extends OpenEnum {
  public static final PasskeyUserVerification PREFERRED = new PasskeyUserVerification("preferred");
  public static final PasskeyUserVerification REQUIRED = new PasskeyUserVerification("required");
  public static final PasskeyUserVerification DISCOURAGED = new PasskeyUserVerification("discouraged");

  private PasskeyUserVerification(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static PasskeyUserVerification of(String value) {
    return value == null || value.isEmpty() ? null : new PasskeyUserVerification(value);
  }
}
