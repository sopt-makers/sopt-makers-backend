package org.sopt.makers.domain.user.adapter;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.user.exception.UserException;
import org.sopt.makers.domain.user.port.PlaygroundCoffeeChatCareerPort.CareerInfo;
import org.sopt.makers.domain.user.port.UserCareerRepositoryPort;

class PlaygroundCoffeeChatCareerAdapterTest {

  private final UserCareerRepositoryPort userCareerRepositoryPort =
      mock(UserCareerRepositoryPort.class);

  private final PlaygroundCoffeeChatCareerAdapter adapter =
      new PlaygroundCoffeeChatCareerAdapter(userCareerRepositoryPort);

  private static final Long USER_ID = 1L;

  @Nested
  @DisplayName("replaceAll")
  class ReplaceAll {

    @Test
    @DisplayName("현재 직장이 2개 이상이면 예외를 던진다")
    void failWhenMultipleCurrentCareers() {
      List<CareerInfo> careers =
          List.of(
              new CareerInfo("카카오", "개발자", true, "2022-01", null),
              new CareerInfo("네이버", "개발자", true, "2021-01", null));

      assertThatThrownBy(() -> adapter.replaceAll(USER_ID, careers))
          .isInstanceOf(UserException.class);
    }

    @Test
    @DisplayName("잘못된 startDate 형식이면 예외를 던진다")
    void failWhenInvalidStartDateFormat() {
      List<CareerInfo> careers = List.of(new CareerInfo("카카오", "개발자", false, "2022/01", "2023-01"));

      assertThatThrownBy(() -> adapter.replaceAll(USER_ID, careers))
          .isInstanceOf(UserException.class);
    }

    @Test
    @DisplayName("잘못된 endDate 형식이면 예외를 던진다")
    void failWhenInvalidEndDateFormat() {
      List<CareerInfo> careers = List.of(new CareerInfo("카카오", "개발자", false, "2022-01", "2023/01"));

      assertThatThrownBy(() -> adapter.replaceAll(USER_ID, careers))
          .isInstanceOf(UserException.class);
    }

    @Test
    @DisplayName("startDate가 endDate보다 늦으면 예외를 던진다")
    void failWhenStartDateAfterEndDate() {
      List<CareerInfo> careers = List.of(new CareerInfo("카카오", "개발자", false, "2024-06", "2023-01"));

      assertThatThrownBy(() -> adapter.replaceAll(USER_ID, careers))
          .isInstanceOf(UserException.class);
    }

    @Test
    @DisplayName("isCurrent가 true여도 startDate는 항상 검증한다")
    void validateStartDateEvenWhenCurrentIsTrue() {
      List<CareerInfo> careers = List.of(new CareerInfo("카카오", "개발자", true, null, null));

      assertThatThrownBy(() -> adapter.replaceAll(USER_ID, careers))
          .isInstanceOf(UserException.class);
    }

    @Test
    @DisplayName("isCurrent가 null이면 현재 직장 카운트에 포함되지 않는다")
    void nullIsCurrentNotCountedAsCurrent() {
      List<CareerInfo> careers =
          List.of(
              new CareerInfo("카카오", "개발자", null, "2022-01", "2023-01"),
              new CareerInfo("네이버", "개발자", null, "2021-01", "2022-01"));

      adapter.replaceAll(USER_ID, careers);

      verify(userCareerRepositoryPort).replaceAll(eq(USER_ID), any());
    }

    @Test
    @DisplayName("endDate가 null이면 범위 검증을 건너뛴다")
    void skipRangeValidationWhenEndDateIsNull() {
      List<CareerInfo> careers = List.of(new CareerInfo("카카오", "개발자", true, "2022-01", null));

      adapter.replaceAll(USER_ID, careers);

      verify(userCareerRepositoryPort).replaceAll(eq(USER_ID), any());
    }

    @Test
    @DisplayName("careers가 null이면 빈 목록으로 교체한다")
    void replaceWithEmptyWhenCareersNull() {
      adapter.replaceAll(USER_ID, null);

      verify(userCareerRepositoryPort).replaceAll(USER_ID, List.of());
    }

    @Test
    @DisplayName("유효한 커리어 목록이면 저장한다")
    void successWithValidCareers() {
      List<CareerInfo> careers =
          List.of(
              new CareerInfo("카카오", "프론트엔드 개발자", true, "2022-03", null),
              new CareerInfo("네이버", "프론트엔드 개발자", false, "2020-01", "2022-02"));

      adapter.replaceAll(USER_ID, careers);

      verify(userCareerRepositoryPort).replaceAll(eq(USER_ID), any());
    }
  }
}
