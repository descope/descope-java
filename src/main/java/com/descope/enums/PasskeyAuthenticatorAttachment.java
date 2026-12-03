package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class PasskeyAuthenticatorAttachment extends OpenEnum {
  public static final PasskeyAuthenticatorAttachment ANY = new PasskeyAuthenticatorAttachment("any");
  public static final PasskeyAuthenticatorAttachment PLATFORM = new PasskeyAuthenticatorAttachment("platform");
  public static final PasskeyAuthenticatorAttachment CROSS_PLATFORM =
      new PasskeyAuthenticatorAttachment("crossplatform");

  private PasskeyAuthenticatorAttachment(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static PasskeyAuthenticatorAttachment of(String value) {
    return value == null || value.isEmpty() ? null : new PasskeyAuthenticatorAttachment(value);
  }
}
