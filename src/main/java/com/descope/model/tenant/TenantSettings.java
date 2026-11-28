package com.descope.model.tenant;

import com.descope.enums.TenantAuthType;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantSettings {
  List<String> domains;
  List<String> selfProvisioningDomains;
  @JsonAlias({"enabled"})
  Boolean sessionSettingsEnabled;
  Integer refreshTokenExpiration;
  String refreshTokenExpirationUnit;
  Integer sessionTokenExpiration;
  String sessionTokenExpirationUnit;
  Boolean enableInactivity;
  Integer inactivityTime;
  String inactivityTimeUnit;
  @JsonAlias({"JITDisabled"})
  Boolean jitDisabled;
  @JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
  TenantAuthType authType; // authType can be either "oidc" or "saml"
}
