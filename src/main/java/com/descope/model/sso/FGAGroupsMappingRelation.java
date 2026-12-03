package com.descope.model.sso;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * An FGA relation granted to users who log in through an SSO configuration.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FGAGroupsMappingRelation {
  /** Required resource identifier of the relation. */
  private String resource;
  /** Required name of the relation definition. */
  private String relationDefinition;
  /** Required namespace of the relation definition. */
  private String namespace;
}
