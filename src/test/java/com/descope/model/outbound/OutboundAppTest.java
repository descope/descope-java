package com.descope.model.outbound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.descope.enums.OutboundAppAccessType;
import com.descope.enums.OutboundAppPrompt;
import com.descope.enums.OutboundAppType;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

public class OutboundAppTest {
  private final ObjectMapper mapper = new ObjectMapper();

  @Test
  public void testKnownValuesMatchConstants() throws JsonProcessingException {
    final OutboundApp app = mapper.readValue(
        "{\"accessType\":\"offline\",\"prompt\":[\"consent\"],\"appType\":\"oauth\"}", OutboundApp.class);
    assertEquals(OutboundAppAccessType.OFFLINE, app.getAccessType());
    assertEquals(Arrays.asList(OutboundAppPrompt.CONSENT), app.getPrompt());
    assertEquals(OutboundAppType.OAUTH, app.getAppType());
  }

  // A value the server adds later must not break parsing
  @Test
  public void testUnknownValuesPassThrough() throws JsonProcessingException {
    final OutboundApp app = mapper.readValue(
        "{\"appType\":\"future\",\"prompt\":[\"later\"]}", OutboundApp.class);
    assertEquals("future", app.getAppType().getValue());
    assertEquals("{\"appType\":\"future\"}", new ObjectMapper().setSerializationInclusion(Include.NON_NULL)
        .writeValueAsString(OutboundAppRequest.builder().appType(app.getAppType()).build()));
    assertEquals(OutboundAppPrompt.of("later"), app.getPrompt().get(0));
  }

  @Test
  public void testEmptyValueIsUnset() throws JsonProcessingException {
    assertNull(mapper.readValue("{\"accessType\":\"\"}", OutboundApp.class).getAccessType());
  }
}
