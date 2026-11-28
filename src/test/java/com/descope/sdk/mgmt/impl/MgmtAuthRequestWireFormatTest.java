package com.descope.sdk.mgmt.impl;

import static com.descope.sdk.TestUtils.MOCK_URL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

import com.descope.enums.DeliveryMethod;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.mgmt.ManagementServices;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.TestUtils;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

// Request bodies as the spec names them
public class MgmtAuthRequestWireFormatTest {

  private static final ObjectMapper MAPPER = new ObjectMapper().setSerializationInclusion(Include.NON_NULL);

  private ManagementServices mgmt;

  @BeforeEach
  void setUp() {
    mgmt = ManagementServiceBuilder.buildServices(TestUtils.getClient());
  }

  private static String postedBody(Runnable call) throws Exception {
    final ApiProxy apiProxy = mock(ApiProxy.class);
    try (MockedStatic<ApiProxyBuilder> mocked = mockStatic(ApiProxyBuilder.class)) {
      mocked.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(apiProxy);
      catchThrowable(call::run);
      final ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
      verify(apiProxy).post(any(), body.capture(), any());
      return MAPPER.writeValueAsString(body.getValue());
    }
  }

  @Test
  void testMagicLinkForTestUserSendsRedirectUrl() throws Exception {
    final String body = postedBody(
        () -> mgmt.getUserService().generateMagicLinkForTestUser("id", MOCK_URL, DeliveryMethod.EMAIL));
    assertThat(body).contains("\"redirectUrl\":\"" + MOCK_URL + "\"").doesNotContain("\"uri\"")
        .doesNotContain("\"URI\"");
  }

  @Test
  void testEnchantedLinkForTestUserSendsRedirectUrl() throws Exception {
    final String body = postedBody(() -> mgmt.getUserService().generateEnchantedLinkForTestUser("id", MOCK_URL));
    assertThat(body).contains("\"redirectUrl\":\"" + MOCK_URL + "\"").doesNotContain("\"uri\"")
        .doesNotContain("\"URI\"");
  }

  @Test
  void testJwtSignInOmitsRevokeOtherSessionsTypes() throws Exception {
    final LoginOptions loginOptions = new LoginOptions();
    loginOptions.setRevokeOtherSessionsTypes(new String[] {"web"});
    final String body = postedBody(() -> mgmt.getJwtService().signIn("id", loginOptions));
    assertThat(body).doesNotContain("revokeOtherSessionsTypes");
  }
}
