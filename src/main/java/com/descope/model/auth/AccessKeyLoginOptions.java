package com.descope.model.auth;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccessKeyLoginOptions {
  private Map<String, Object> customClaims;
  private String selectedTenant;
  /**
   * For a key bound to a resource: one of the resource's URIs, which must match exactly. The token audience is the
   * resource's URIs either way.
   */
  private String resource;

  // keeps the customClaims-only constructor
  public AccessKeyLoginOptions(Map<String, Object> customClaims) {
    this(customClaims, null, null);
  }
}
