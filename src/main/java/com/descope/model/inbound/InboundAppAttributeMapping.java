package com.descope.model.inbound;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppAttributeMapping {
  private String name;
  private String email;
  private String phoneNumber;
  private String group;
  private String givenName;
  private String middleName;
  private String familyName;
  private String picture;
  private Map<String, String> customAttributes;
}
