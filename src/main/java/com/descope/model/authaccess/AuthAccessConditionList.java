package com.descope.model.authaccess;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Lets an update tell absent (keep) from empty (clear)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthAccessConditionList {
  private List<AuthAccessCondition> items;
}
