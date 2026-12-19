package org.sopt.makers.api.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import org.springframework.web.filter.CorsFilter;

class CrewCorsTest {
  @Test
  void 신청_사전요청은_허용된_출처에서만_토큰을_받는다() throws Exception {
    for (String origin :
        java.util.List.of(
            "https://crew-dev.sopt.org",
            "https://playground.sopt.org",
            "https://sopt-internal-dev.sopt.org",
            "https://untrusted.example")) {
      var req = new MockHttpServletRequest("OPTIONS", "/meeting/v2/apply");
      req.addHeader("Origin", origin);
      req.addHeader("Access-Control-Request-Method", "POST");
      req.addHeader(
          "Access-Control-Request-Headers", "authorization,content-type,x-turnstile-token");
      var res = new MockHttpServletResponse();
      new CorsFilter(new CorsConfig().corsConfigurationSource())
          .doFilter(req, res, new MockFilterChain());
      if (origin.endsWith(".example")) {
        assertThat(res.getStatus()).isEqualTo(403);
        continue;
      }
      assertThat(res.getStatus()).isEqualTo(200);
      assertThat(res.getHeader("Access-Control-Allow-Origin")).isEqualTo(origin);
      assertThat(res.getHeader("Access-Control-Allow-Headers"))
          .containsIgnoringCase("x-turnstile-token");
    }
  }
}
