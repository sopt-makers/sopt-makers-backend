package org.sopt.makers.api.controller.playground.sopmodam;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.StringJoiner;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamNotificationTargetType;

final class SopmodamNotificationTargetCsv {

  private static final String HEADER = "user_id";
  private static final DateTimeFormatter FILE_NAME_TIME_FORMAT =
      DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");

  private SopmodamNotificationTargetCsv() {}

  // 알림 발송 템플릿 형식: 헤더 user_id, 행마다 끝에 쉼표, LF 줄바꿈, 마지막 줄 개행 없음
  static String toCsv(List<Long> userIds) {
    StringJoiner csv = new StringJoiner("\n");
    csv.add(HEADER);
    userIds.forEach(userId -> csv.add(userId + ","));
    return csv.toString();
  }

  static String toFileName(Long roundId, SopmodamNotificationTargetType type, LocalDateTime now) {
    String typeName = type.name().toLowerCase().replace('_', '-');
    return String.format(
        "sopmodam-round%d-%s-%s.csv", roundId, typeName, now.format(FILE_NAME_TIME_FORMAT));
  }
}
