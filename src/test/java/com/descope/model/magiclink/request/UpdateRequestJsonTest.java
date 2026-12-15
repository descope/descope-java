package com.descope.model.magiclink.request;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class UpdateRequestJsonTest {
  // the mapper AbstractProxyImpl sends request bodies with
  private final ObjectMapper mapper = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);

  // the update routes have no crossDevice field, so it's never sent
  @Test
  void updateEmailRequestDoesNotSendCrossDevice() throws Exception {
    String json = mapper.writeValueAsString(
        UpdateEmailRequest.builder().loginId("someone").email("someone@example.com").crossDevice(false).build());
    assertThat(json).doesNotContain("crossDevice").contains("\"email\":\"someone@example.com\"");
  }

  @Test
  void updatePhoneRequestDoesNotSendCrossDevice() throws Exception {
    String json = mapper.writeValueAsString(
        UpdatePhoneRequest.builder().loginId("someone").phone("+15555555555").crossDevice(false).build());
    assertThat(json).doesNotContain("crossDevice").contains("\"phone\":\"+15555555555\"");
  }
}
