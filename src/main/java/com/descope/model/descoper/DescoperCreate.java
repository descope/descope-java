package com.descope.model.descoper;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DescoperCreate {
  // Email only for now
  private String loginId;
  private DescoperAttributes attributes;
  private Boolean sendInvite;
  private DescoperRBAC rbac;
}
