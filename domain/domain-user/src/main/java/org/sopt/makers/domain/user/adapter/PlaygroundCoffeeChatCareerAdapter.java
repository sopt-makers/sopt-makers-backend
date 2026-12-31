package org.sopt.makers.domain.user.adapter;

import static org.sopt.makers.core.constant.TimeExpressionConstant.YEAR_MONTH;
import static org.sopt.makers.domain.user.exception.UserFailure.INVALID_CAREER_DATE;
import static org.sopt.makers.domain.user.exception.UserFailure.MULTIPLE_CURRENT_CAREERS;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.user.UserCareer;
import org.sopt.makers.domain.user.exception.UserException;
import org.sopt.makers.domain.user.port.PlaygroundCoffeeChatCareerPort;
import org.sopt.makers.domain.user.port.UserCareerRepositoryPort;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PlaygroundCoffeeChatCareerAdapter implements PlaygroundCoffeeChatCareerPort {

  private static final DateTimeFormatter YEAR_MONTH_FORMATTER =
      DateTimeFormatter.ofPattern(YEAR_MONTH);

  private final UserCareerRepositoryPort userCareerRepositoryPort;

  @Override
  public void replaceAll(Long userId, List<CareerInfo> careers) {
    if (careers == null || careers.isEmpty()) {
      userCareerRepositoryPort.replaceAll(userId, List.of());
      return;
    }

    long currentCount = careers.stream().filter(c -> Boolean.TRUE.equals(c.isCurrent())).count();
    if (currentCount > 1) {
      throw new UserException(MULTIPLE_CURRENT_CAREERS);
    }

    careers.forEach(this::validateDateRange);

    List<UserCareer> userCareers =
        careers.stream()
            .map(
                c ->
                    UserCareer.of(
                        null,
                        userId,
                        c.companyName(),
                        c.title(),
                        c.startDate(),
                        c.endDate(),
                        c.isCurrent()))
            .toList();

    userCareerRepositoryPort.replaceAll(userId, userCareers);
  }

  private void validateDateRange(CareerInfo career) {
    YearMonth start = parseYearMonth(career.startDate());

    if (career.endDate() == null) {
      return;
    }

    YearMonth end = parseYearMonth(career.endDate());
    if (start.isAfter(end)) {
      throw new UserException(INVALID_CAREER_DATE);
    }
  }

  private YearMonth parseYearMonth(String date) {
    if (date == null || date.isBlank()) {
      throw new UserException(INVALID_CAREER_DATE);
    }
    try {
      return YearMonth.parse(date, YEAR_MONTH_FORMATTER);
    } catch (DateTimeParseException e) {
      throw new UserException(INVALID_CAREER_DATE);
    }
  }
}
