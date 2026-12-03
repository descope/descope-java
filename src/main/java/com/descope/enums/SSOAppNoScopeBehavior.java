package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class SSOAppNoScopeBehavior extends OpenEnum {
  public static final SSOAppNoScopeBehavior LEGACY_NO_SCOPE_POLICY = new SSOAppNoScopeBehavior("legacyNoScopePolicy");
  public static final SSOAppNoScopeBehavior GRANT_DEFAULT_SCOPES = new SSOAppNoScopeBehavior("grantDefaultScopes");
  public static final SSOAppNoScopeBehavior GRANT_ALL_SCOPES = new SSOAppNoScopeBehavior("grantAllScopes");

  private SSOAppNoScopeBehavior(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static SSOAppNoScopeBehavior of(String value) {
    return value == null || value.isEmpty() ? null : new SSOAppNoScopeBehavior(value);
  }
}
