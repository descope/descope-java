package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class PasskeyRequireResidentKey extends OpenEnum {
  public static final PasskeyRequireResidentKey UNSPECIFIED = new PasskeyRequireResidentKey("unspecified");
  public static final PasskeyRequireResidentKey TRUE = new PasskeyRequireResidentKey("true");
  public static final PasskeyRequireResidentKey FALSE = new PasskeyRequireResidentKey("false");

  private PasskeyRequireResidentKey(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static PasskeyRequireResidentKey of(String value) {
    return value == null || value.isEmpty() ? null : new PasskeyRequireResidentKey(value);
  }
}
