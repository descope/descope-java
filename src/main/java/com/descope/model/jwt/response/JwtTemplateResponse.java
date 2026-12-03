package com.descope.model.jwt.response;

import com.descope.model.jwt.JwtTemplate;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JwtTemplateResponse {
  private JwtTemplate template;
}
