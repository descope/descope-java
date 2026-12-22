package com.descope.model.user.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

public class UserHistoryResponseTest {

  private final ObjectMapper mapper = new ObjectMapper();

  @Test
  public void testSelectedTenant() throws JsonProcessingException {
    UserHistoryResponse history = mapper.readValue(
        "{\"userId\":\"U1\",\"loginTime\":32,\"city\":\"aa\",\"country\":\"bb\",\"ip\":\"1.1.1.1\","
            + "\"selectedTenant\":\"T1\"}",
        UserHistoryResponse.class);
    assertEquals(new UserHistoryResponse("U1", 32, "aa", "bb", "1.1.1.1", "T1"), history);
  }

  @Test
  public void testFiveArgumentConstructorStillWorks() {
    UserHistoryResponse history = new UserHistoryResponse("U1", 32, "aa", "bb", "1.1.1.1");
    assertEquals("1.1.1.1", history.getIp());
    assertNull(history.getSelectedTenant());
  }
}
