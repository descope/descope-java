package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class PasskeyResidentKey extends OpenEnum {
  public static final PasskeyResidentKey DISCOURAGED = new PasskeyResidentKey("discouraged");
  public static final PasskeyResidentKey PREFERRED = new PasskeyResidentKey("preferred");
  public static final PasskeyResidentKey REQUIRED = new PasskeyResidentKey("required");

  private PasskeyResidentKey(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static PasskeyResidentKey of(String value) {
    return value == null || value.isEmpty() ? null : new PasskeyResidentKey(value);
  }
}
