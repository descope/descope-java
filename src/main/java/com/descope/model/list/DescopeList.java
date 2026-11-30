package com.descope.model.list;

import com.descope.enums.ListType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DescopeList {
  private String id;
  private String name;
  private String description;
  private ListType type;
  // Strings for texts and ips lists, an object for json lists
  private Object data;
}
