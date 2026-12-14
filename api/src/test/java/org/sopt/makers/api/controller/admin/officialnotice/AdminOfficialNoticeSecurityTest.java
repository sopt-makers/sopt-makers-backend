package org.sopt.makers.api.controller.admin.officialnotice;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.sopt.makers.api.common.config.SecurityConfig;
import org.sopt.makers.api.common.config.SecurityProperty;
import org.sopt.makers.api.common.exception.GlobalExceptionHandler;
import org.sopt.makers.api.common.security.authentication.CustomAuthentication;
import org.sopt.makers.api.common.security.filter.ApiKeyAuthenticationFilter;
import org.sopt.makers.api.common.security.filter.AuthenticationExceptionFilter;
import org.sopt.makers.api.common.security.filter.JwtAuthenticationFilter;
import org.sopt.makers.api.common.security.jwt.JwtAccessTokenService;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeImageService;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@SpringJUnitWebConfig(AdminOfficialNoticeSecurityTest.Config.class)
@ActiveProfiles("prod")
class AdminOfficialNoticeSecurityTest {
  private static final String BASE = "/api/v1/notices";

  @Autowired private WebApplicationContext context;
  @Autowired private OfficialNoticeService service;
  @Autowired private OfficialNoticeImageService imageService;
  @Autowired private JwtAccessTokenService tokenService;
  private MockMvc mvc;

  @BeforeEach
  void setUp() {
    reset(service, imageService, tokenService);
    when(tokenService.parse("Bearer admin"))
        .thenAnswer(
            invocation ->
                new CustomAuthentication("1", "", List.of(new SimpleGrantedAuthority("ADMIN"))));
    when(tokenService.parse("Bearer user"))
        .thenAnswer(
            invocation ->
                new CustomAuthentication("2", "", List.of(new SimpleGrantedAuthority("USER"))));
    mvc =
        MockMvcBuilders.webAppContextSetup(context)
            .addFilters(context.getBean(FilterChainProxy.class))
            .build();
  }

  @Test
  @DisplayName("ADMIN 권한이 있는 사용자는 공지 관리 API에 접근할 수 있다")
  void allowsAdmin() throws Exception {
    when(service.getNotices(null, null, 0, 20))
        .thenReturn(new OfficialNoticeService.NoticeListResult(List.of(), 0));
    mvc.perform(get(BASE).header("Authorization", "Bearer admin")).andExpect(status().isOk());
    verify(service).getNotices(null, null, 0, 20);
  }

  @ParameterizedTest
  @MethodSource("adminRoutes")
  @DisplayName("일반 사용자 토큰으로는 공지 관리 API에 접근할 수 없다")
  void rejectsNonAdmin(HttpMethod method, String path) throws Exception {
    mvc.perform(
            request(method, path)
                .header("Authorization", "Bearer user")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isForbidden());
    verifyNoInteractions(service, imageService);
  }

  @ParameterizedTest
  @MethodSource("adminRoutes")
  @DisplayName("공지 관리 API는 JWT 없이 접근할 수 없다")
  void requiresJwt(HttpMethod method, String path) throws Exception {
    mvc.perform(request(method, path).contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isUnauthorized());
    verifyNoInteractions(service, imageService);
  }

  private static Stream<Arguments> adminRoutes() {
    return Stream.of(
        Arguments.of(HttpMethod.POST, BASE + "/images/presigned-url"),
        Arguments.of(HttpMethod.POST, BASE),
        Arguments.of(HttpMethod.GET, BASE),
        Arguments.of(HttpMethod.GET, BASE + "/1"),
        Arguments.of(HttpMethod.PUT, BASE + "/1"),
        Arguments.of(HttpMethod.DELETE, BASE + "/1"),
        Arguments.of(HttpMethod.GET, BASE + "/target-count?targetType=ACTIVE"),
        Arguments.of(HttpMethod.POST, BASE + "/1/reminders"));
  }

  @Configuration
  @EnableWebMvc
  @EnableSpringDataWebSupport
  @Import({
    SecurityConfig.class,
    AdminOfficialNoticeController.class,
    GlobalExceptionHandler.class,
    JwtAuthenticationFilter.class,
    ApiKeyAuthenticationFilter.class,
    AuthenticationExceptionFilter.class
  })
  static class Config {
    @Bean
    OfficialNoticeService officialNoticeService() {
      return mock(OfficialNoticeService.class);
    }

    @Bean
    OfficialNoticeImageService officialNoticeImageService() {
      return mock(OfficialNoticeImageService.class);
    }

    @Bean
    JwtAccessTokenService tokenService() {
      return mock(JwtAccessTokenService.class);
    }

    @Bean
    ObjectMapper objectMapper() {
      return JsonMapper.builder().build();
    }

    @Bean
    SecurityProperty securityProperty() {
      return new SecurityProperty(
          new SecurityProperty.Api(Map.of("monitoring", "test-key"), List.of("/actuator")), null);
    }
  }
}
