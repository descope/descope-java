package com.descope.model.auth;

import com.descope.enums.OAuthPrompt;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OAuthStartOptions {
  private List<OAuthPrompt> prompt;
  private String loginHint;
  private String initiatedEmail;
}
