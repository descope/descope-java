package com.descope.model.user;

import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** A user's membership in a family, with its roles and family scoped custom attributes. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssociatedFamily {
  private String familyId;
  private List<String> roleNames;
  private Map<String, Object> familyScopedAttributes;
}
