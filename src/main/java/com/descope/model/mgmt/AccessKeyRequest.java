package com.descope.model.mgmt;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.List;
import java.util.Map;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AccessKeyRequest {
  private String name;
  private String description;
  @JsonFormat(shape = JsonFormat.Shape.STRING)
  private long expireTime;
  private List<String> roleNames;
  private List<Map<String, Object>> keyTenants;
  private String userId;
  private Map<String, Object> customClaims;
  private List<String> permittedIps;
}
