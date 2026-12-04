package com.descope.model.scim;

import com.descope.model.mgmt.AccessKeyResponseDetails;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SCIMAccessKey {
  private AccessKeyResponseDetails key;
  private String ssoId;
}
