package com.descope.model.jwt;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JwtTemplateValidationIssue {
  private String field;
  // Stable identifier, e.g. NAME_MISSING
  private String code;
  private String message;
  private String hint;
}
