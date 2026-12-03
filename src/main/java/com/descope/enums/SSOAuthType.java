package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SSOAuthType extends OpenEnum {
  public static final SSOAuthType NONE = new SSOAuthType("none");
  public static final SSOAuthType SAML = new SSOAuthType("saml");
  public static final SSOAuthType OIDC = new SSOAuthType("oidc");

  private SSOAuthType(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SSOAuthType of(String value) {
    return value == null || value.isEmpty() ? null : new SSOAuthType(value);
  }
}
