package org.sopt.makers.api.controller.playground.sopmodam;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.api.common.config.SecurityConfig;
import org.sopt.makers.api.common.config.SecurityProperty;
import org.sopt.makers.api.common.exception.GlobalExceptionHandler;
import org.sopt.makers.api.common.security.AdminKeyValidator;
import org.sopt.makers.api.common.security.filter.ApiKeyAuthenticationFilter;
import org.sopt.makers.api.common.security.filter.AuthenticationExceptionFilter;
import org.sopt.makers.api.common.security.filter.JwtAuthenticationFilter;
import org.sopt.makers.api.common.security.jwt.JwtAccessTokenService;
import org.sopt.makers.domain.playground.sopmodam.service.SopmodamAdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@SpringJUnitWebConfig(SopmodamAdminSecurityTest.Config.class)
@ActiveProfiles("prod")
@TestPropertySource(properties = "admin.key=" + SopmodamAdminSecurityTest.ADMIN_KEY)
class SopmodamAdminSecurityTest {

  static final String ADMIN_KEY = "test-admin-key";

  @Autowired private WebApplicationContext context;
  @Autowired private SopmodamAdminService sopmodamAdminService;
  @Autowired private JwtAccessTokenService tokens;
  private MockMvc mvc;

  @BeforeEach
  void setUp() {
    reset(sopmodamAdminService, tokens);
    mvc =
        MockMvcBuilders.webAppContextSetup(context)
            .addFilters(context.getBean(FilterChainProxy.class))
            .build();
  }

  @Test
  @DisplayName("솝모담 어드민 API 는 JWT 없이 admin-key 로 호출할 수 있다")
  void allowsAdminKeyWithoutJwt() throws Exception {
    when(sopmodamAdminService.getRounds()).thenReturn(List.of());

    mvc.perform(get("/api/v1/admin/sopmodam/rounds").header("admin-key", ADMIN_KEY))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));
    verifyNoInteractions(tokens);
  }

  @Test
  @DisplayName("admin-key 헤더가 없으면 403")
  void rejectsMissingAdminKey() throws Exception {
    mvc.perform(get("/api/v1/admin/sopmodam/rounds"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.success").value(false));
    verifyNoInteractions(sopmodamAdminService);
  }

  @Test
  @DisplayName("다른 /api/v1/admin 경로는 여전히 JWT 가 필요하다")
  void otherAdminPathsStillRequireJwt() throws Exception {
    mvc.perform(get("/api/v1/admin/other").header("admin-key", ADMIN_KEY))
        .andExpect(status().isUnauthorized());
  }

  @Test
  @DisplayName("알림 대상은 BaseResponse 없이 CSV 파일로 내려간다")
  void notificationTargetsAsCsv() throws Exception {
    when(sopmodamAdminService.getNotificationTargetIds(anyLong(), any()))
        .thenReturn(List.of(3L, 7L));

    mvc.perform(
            get("/api/v1/admin/sopmodam/rounds/1/notification-targets")
                .param("type", "NOT_VOTED")
                .header("admin-key", ADMIN_KEY))
        .andExpect(status().isOk())
        .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
        .andExpect(
            header()
                .string(
                    "Content-Disposition",
                    "attachment; filename=\"sopmodam-round1-not-voted-20261022-1530.csv\""))
        .andExpect(content().string("user_id\n3,\n7,"));
  }

  @Configuration
  @EnableWebMvc
  @Import({
    SecurityConfig.class,
    SopmodamAdminController.class,
    AdminKeyValidator.class,
    GlobalExceptionHandler.class,
    JwtAuthenticationFilter.class,
    ApiKeyAuthenticationFilter.class,
    AuthenticationExceptionFilter.class
  })
  static class Config {
    @Bean
    SopmodamAdminService sopmodamAdminService() {
      return mock(SopmodamAdminService.class);
    }

    @Bean
    JwtAccessTokenService tokens() {
      return mock(JwtAccessTokenService.class);
    }

    @Bean
    Clock clock() {
      return Clock.fixed(Instant.parse("2026-10-22T06:30:00Z"), ZoneId.of("UTC"));
    }

    @Bean
    ObjectMapper objectMapper() {
      return JsonMapper.builder().build();
    }

    @Bean
    SecurityProperty securityProperty() {
      return new SecurityProperty(new SecurityProperty.Api(Map.of(), List.of()), null);
    }
  }
}
