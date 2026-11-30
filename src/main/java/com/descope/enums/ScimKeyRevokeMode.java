package com.descope.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public final class ScimKeyRevokeMode extends OpenEnum {
  public static final ScimKeyRevokeMode DELETE = new ScimKeyRevokeMode("SCIM_KEY_REVOKE_MODE_DELETE");
  public static final ScimKeyRevokeMode DEACTIVATE = new ScimKeyRevokeMode("SCIM_KEY_REVOKE_MODE_DEACTIVATE");

  private ScimKeyRevokeMode(String value) {
    super(value);
  }

  // Unknown values pass through; "" means unset
  @JsonCreator
  public static ScimKeyRevokeMode of(String value) {
    return value == null || value.isEmpty() ? null : new ScimKeyRevokeMode(value);
  }
}
