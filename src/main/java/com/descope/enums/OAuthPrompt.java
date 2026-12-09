package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class OAuthPrompt extends OpenEnum {
  public static final OAuthPrompt NONE = new OAuthPrompt("none");
  public static final OAuthPrompt LOGIN = new OAuthPrompt("login");
  public static final OAuthPrompt CONSENT = new OAuthPrompt("consent");
  public static final OAuthPrompt SELECT_ACCOUNT = new OAuthPrompt("select_account");

  private OAuthPrompt(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static OAuthPrompt of(String value) {
    return value == null || value.isEmpty() ? null : new OAuthPrompt(value);
  }
}
