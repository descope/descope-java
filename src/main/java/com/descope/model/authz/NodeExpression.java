package com.descope.model.authz;

import com.descope.enums.NodeExpressionType;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(Include.NON_NULL)
public class NodeExpression {
  @JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
  NodeExpressionType neType;
  String relationDefinition;
  String relationDefinitionNamespace;
  String targetRelationDefinition;
  String targetRelationDefinitionNamespace;
}
