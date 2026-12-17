package org.sopt.makers.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import okhttp3.OkHttpClient;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.auth.port.OAuthAuthenticatorPort;
import org.sopt.makers.domain.auth.port.SmsSenderPort;
import org.sopt.makers.domain.auth.port.TokenIssuerPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class SoptMakersApplicationTests {

  @MockitoBean OAuthAuthenticatorPort oAuthAuthenticatorPort;
  @MockitoBean TokenIssuerPort tokenIssuerPort;
  @MockitoBean SmsSenderPort smsSenderPort;
  @MockitoBean OkHttpClient gabiaOkHttpClient;

  @Test
  void contextLoads() {}

  @Autowired WebApplicationContext context;

  @Test
  void crewOpenApiExposesDataTypes() throws Exception {
    var mvc = MockMvcBuilders.webAppContextSetup(context).build();
    var json =
        mvc.perform(get("/v3/api-docs/Crew"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsByteArray();
    var doc = new tools.jackson.databind.ObjectMapper().readTree(json);
    var schemas = doc.path("components").path("schemas");
    for (var path :
        List.of(
            "/meeting/v2",
            "/dining/v2",
            "/user/v2/profile/me",
            "/api/v2/map/markers",
            "/post/v2/{postId}")) {
      var ref =
          doc.path("paths")
              .path(path)
              .path("get")
              .path("responses")
              .path("200")
              .path("content")
              .properties()
              .iterator()
              .next()
              .getValue()
              .path("schema")
              .path("$ref")
              .asString();
      var data =
          schemas.path(ref.substring(ref.lastIndexOf('/') + 1)).path("properties").path("data");
      assertThat(data.has("$ref")).as(path + " " + data).isTrue();
    }
    assertThat(
            schemas.path("BaseResponseObject").path("properties").path("data").path("oneOf").size())
        .isEqualTo(2);
    assertThat(schemas.path("MumuTextResponse").path("properties").has("mumuText")).isTrue();
    assertThat(schemas.path("AdminMumuTextResponse").path("properties").has("category")).isTrue();
    assertThat(doc.path("paths").path("/meeting/v2").path("post").path("responses").has("201"))
        .isTrue();
    for (var entry : schemas.properties()) {
      if (entry.getKey().startsWith("BaseResponse")) {
        assertThat(entry.getValue().path("properties").path("data").size())
            .as(entry.getKey())
            .isPositive();
      }
    }
    java.nio.file.Files.write(java.nio.file.Path.of("build/crew-openapi.json"), json);
  }
}
