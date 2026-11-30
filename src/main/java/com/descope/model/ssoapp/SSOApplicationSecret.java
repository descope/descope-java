package com.descope.model.ssoapp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOApplicationSecret {
  private String id;
  private String name;
  /**
   * One of "active", "disabled" or "expired".
   */
  private String status;
  /**
   * Epoch seconds; 0 means the secret never expires.
   */
  private Integer expireTime;
  /**
   * Epoch seconds.
   */
  private Integer createdTime;
}
