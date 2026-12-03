package com.descope.model.ssoapp;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOApplicationRevokeSecretResponse {
  /** The application's remaining secrets. */
  private List<SSOApplicationSecretMeta> secrets;
}
