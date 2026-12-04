package com.descope.model.scim;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SCIMActivateAccessKeysResponse {
  private List<String> activatedKeyIds;
}
