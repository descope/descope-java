package com.descope.model.authaccess;

import com.descope.enums.AuthAccessDefaultAction;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthAccessSettings {
  private AuthAccessDefaultAction defaultAction;
  // Full evaluation order; when set, must list every rule exactly once
  private List<String> ruleIds;
}
