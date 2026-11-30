package com.descope.model.ssoapp;

import com.descope.model.customattributes.CustomAttributeOption;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOApplicationCustomAttribute {
  private String name;
  /**
   * 1 text, 2 number, 3 boolean, 4 single select, 5 multi select, 6 date, 7 month and day.
   */
  private Integer type;
  /**
   * The options of a single or multi select attribute.
   */
  private List<CustomAttributeOption> options;
  private String displayName;
  private List<String> viewPermissions;
  private List<String> editPermissions;
  private Boolean editable;
  /**
   * Optional default value: a string, number, boolean or list of strings matching the type.
   */
  private Object defaultValue;
}
