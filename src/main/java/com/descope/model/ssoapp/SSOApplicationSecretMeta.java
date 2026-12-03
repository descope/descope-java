package com.descope.model.ssoapp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * An sso application secret, without its value.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOApplicationSecretMeta {
  private String id;
  /** A label for the secret. */
  private String name;
  /** The secret's status, such as "active", "disabled" or "expired". */
  private String status;
  /** Epoch seconds; 0 means it never expires. */
  private Integer expireTime;
  /** Epoch seconds. */
  private Integer createdTime;
}
