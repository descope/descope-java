package com.descope.model.tenant;

import com.descope.enums.SSOAuthType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdditionalSSOConfiguration {
  private String ssoId;
  private String name;
  private SSOAuthType authType;
}
