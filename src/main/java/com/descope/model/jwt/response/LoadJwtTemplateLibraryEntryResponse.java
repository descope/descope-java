package com.descope.model.jwt.response;

import com.descope.model.jwt.JwtTemplateLibraryEntry;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoadJwtTemplateLibraryEntryResponse {
  private JwtTemplateLibraryEntry entry;
}
