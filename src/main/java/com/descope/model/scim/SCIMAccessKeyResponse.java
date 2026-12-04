package com.descope.model.scim;

import com.descope.model.mgmt.AccessKeyResponseDetails;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SCIMAccessKeyResponse {
  private String cleartext;
  private AccessKeyResponseDetails key;
  private String scimUrl;
  private List<String> revokedKeyIds;
}
