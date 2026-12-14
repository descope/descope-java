package com.descope.model.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.user.response.UserResponse;
import org.junit.jupiter.api.Test;

public class AuthenticationInfoTest {
  @Test
  void testFromCopiesResponseFields() {
    Token token = Token.builder().jwt("session").build();
    Token refreshToken = Token.builder().jwt("refresh").build();
    UserResponse user = new UserResponse();
    IDPResponse idpResponse = new IDPResponse();
    JWTResponse jwtResponse = new JWTResponse("s", "r", "example.com", "/", 60, 120, user, true, idpResponse,
        true);
    jwtResponse.setCookieName("DSR");
    jwtResponse.setSessionCookieName("DS");
    jwtResponse.setSessionCookieDomain("session.example.com");
    jwtResponse.setExternalToken("ext");
    jwtResponse.setTenantSSOID("tenant1");
    jwtResponse.setTrustedDeviceJwt("trusted");
    jwtResponse.setKnownDeviceJwt("known");
    jwtResponse.setNextRefreshSeconds(30);
    jwtResponse.setExternalPasskey(true);

    AuthenticationInfo info = AuthenticationInfo.from(jwtResponse, token, refreshToken);
    assertThat(info.getToken()).isSameAs(token);
    assertThat(info.getRefreshToken()).isSameAs(refreshToken);
    assertThat(info.getUser()).isSameAs(user);
    assertThat(info.getFirstSeen()).isTrue();
    assertThat(info.getIdpResponse()).isSameAs(idpResponse);
    assertThat(info.getCookieDomain()).isEqualTo("example.com");
    assertThat(info.getCookiePath()).isEqualTo("/");
    assertThat(info.getCookieMaxAge()).isEqualTo(60);
    assertThat(info.getCookieExpiration()).isEqualTo(120);
    assertThat(info.getCookieName()).isEqualTo("DSR");
    assertThat(info.getSessionCookieName()).isEqualTo("DS");
    assertThat(info.getSessionCookieDomain()).isEqualTo("session.example.com");
    assertThat(info.getExternalToken()).isEqualTo("ext");
    assertThat(info.getTenantSSOID()).isEqualTo("tenant1");
    assertThat(info.getTrustedDeviceJwt()).isEqualTo("trusted");
    assertThat(info.getKnownDeviceJwt()).isEqualTo("known");
    assertThat(info.getNextRefreshSeconds()).isEqualTo(30);
    assertThat(info.getExternalPasskey()).isTrue();
    // Management JWT paths never read it
    assertThat(info.getSsoAuthenticationOnly()).isNull();
  }
}
