package com.descope.model.managementkey;

import com.descope.enums.ManagementKeyStatus;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ManagementKey {
  private String id;
  private String name;
  private String description;
  private ManagementKeyStatus status;
  private Long createdTime;
  private Long expireTime;
  private List<String> permittedIps;
  private ManagementKeyReBac reBac;
  private Long version;
  private Long authzVersion;
  private WIFTrustedIssuer trustedIssuer;
}
