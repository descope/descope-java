package com.descope.model.jwt.request;

import com.descope.model.jwt.JwtTemplate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidateJwtTemplateRequest {
  private String id;
  private JwtTemplate template;
}
