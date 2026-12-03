package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SAMLPrompt extends OpenEnum {
  public static final SAMLPrompt NONE = new SAMLPrompt("none");
  public static final SAMLPrompt LOGIN = new SAMLPrompt("login");
  public static final SAMLPrompt CONSENT = new SAMLPrompt("consent");
  public static final SAMLPrompt SELECT_ACCOUNT = new SAMLPrompt("select_account");

  private SAMLPrompt(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SAMLPrompt of(String value) {
    return value == null || value.isEmpty() ? null : new SAMLPrompt(value);
  }
}
