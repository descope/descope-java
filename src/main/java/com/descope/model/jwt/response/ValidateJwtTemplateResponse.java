package com.descope.model.jwt.response;

import com.descope.model.jwt.JwtTemplateValidationIssue;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ValidateJwtTemplateResponse {
  private Boolean valid;
  private List<JwtTemplateValidationIssue> issues;
}
