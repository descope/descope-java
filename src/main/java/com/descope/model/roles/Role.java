package com.descope.model.roles;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Role {
  private String name;
  private String tenantId;
  private String description;
  private List<String> permissionNames;
  @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
  private Long createdTime;
}
