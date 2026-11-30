package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class InboundAppNoScopeBehavior extends OpenEnum {
  public static final InboundAppNoScopeBehavior LEGACY_NO_SCOPE_POLICY =
      new InboundAppNoScopeBehavior("legacyNoScopePolicy");
  public static final InboundAppNoScopeBehavior GRANT_DEFAULT_SCOPES =
      new InboundAppNoScopeBehavior("grantDefaultScopes");
  public static final InboundAppNoScopeBehavior GRANT_ALL_SCOPES = new InboundAppNoScopeBehavior("grantAllScopes");

  private InboundAppNoScopeBehavior(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static InboundAppNoScopeBehavior of(String value) {
    return value == null || value.isEmpty() ? null : new InboundAppNoScopeBehavior(value);
  }
}
