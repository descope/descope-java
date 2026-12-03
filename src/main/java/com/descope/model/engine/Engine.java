package com.descope.model.engine;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Engine {
  private String id;
  private String name;
  // Only set by create, empty when loaded; rotateEngineSecret returns the new secret directly
  private String secret;
  // Epoch seconds
  private Integer createdTime;
}
