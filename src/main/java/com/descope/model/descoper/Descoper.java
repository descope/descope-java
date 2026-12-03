package com.descope.model.descoper;

import com.descope.enums.DescoperStatus;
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
public class Descoper {
  private String id;
  private DescoperAttributes attributes;
  private DescoperRBAC rbac;
  private DescoperStatus status;
  @JsonProperty("loginIDs")
  private List<String> loginIds;
}
