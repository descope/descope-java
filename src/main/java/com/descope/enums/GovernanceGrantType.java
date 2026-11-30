package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class GovernanceGrantType extends OpenEnum {
  public static final GovernanceGrantType AUTH_CODE = new GovernanceGrantType("authCode");
  public static final GovernanceGrantType CLIENT_CREDENTIALS = new GovernanceGrantType("clientCredentials");
  public static final GovernanceGrantType JWT_BEARER = new GovernanceGrantType("jwtBearer");
  public static final GovernanceGrantType CIBA = new GovernanceGrantType("ciba");

  private GovernanceGrantType(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static GovernanceGrantType of(String value) {
    return value == null || value.isEmpty() ? null : new GovernanceGrantType(value);
  }
}
