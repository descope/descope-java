package com.descope.model.group;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** An FGA relation the members of a custom group get: relationDefinition on resource, in namespace. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupFGARelation {
  private String resource;
  private String relationDefinition;
  private String namespace;
}
