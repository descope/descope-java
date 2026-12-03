package com.descope.model.customattributes;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CustomAttribute {
  private String name;
  private int type;
  private List<CustomAttributeOption> options;
  private String displayName;
  private List<String> viewPermissions;
  private List<String> editPermissions;
  /** A string, number, boolean or list of strings matching the attribute type. */
  private Object defaultValue;

  // Keeps the constructor callers used before the permissions and default value
  public CustomAttribute(String name, int type, List<CustomAttributeOption> options, String displayName) {
    this.name = name;
    this.type = type;
    this.options = options;
    this.displayName = displayName;
  }
}
