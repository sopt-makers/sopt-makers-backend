package org.sopt.makers.domain.admin.alarm.service;

import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.core.type.Part;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.alarm.AlarmTargetPart;
import org.sopt.makers.domain.admin.alarm.exception.AlarmException;
import org.sopt.makers.domain.admin.alarm.exception.AlarmFailure;
import org.sopt.makers.domain.admin.alarm.port.AlarmMemberQueryPort;
import org.springframework.stereotype.Component;

/**
 * 발송 대상을 사용자 ID 목록으로 푼다. 결과는 alarms.targets에 저장되고, 공지 상세의 수신자 확인({@link AlarmTarget#includes})이 이
 * 값을 쓴다.
 */
@Component
@RequiredArgsConstructor
public class AlarmTargetResolver {

  private final AlarmMemberQueryPort alarmMemberQueryPort;

  /**
   * @param activeGeneration 활동 회원(ACTIVE)을 찾을 기수
   */
  public List<String> resolveTargetIds(AlarmTarget target, int activeGeneration) {
    List<Long> userIds =
        switch (target.targetType()) {
          case CSV -> null;
          case ALL -> alarmMemberQueryPort.findAllUserIds();
          case ACTIVE ->
              alarmMemberQueryPort.findActiveUserIdsByGenerationAndPart(
                  activeGeneration, toPart(target.targetPart()));
        };
    if (userIds == null) {
      return target.targetIds();
    }
    return userIds.stream().filter(Objects::nonNull).map(String::valueOf).toList();
  }

  private static Part toPart(AlarmTargetPart targetPart) {
    if (targetPart == null || AlarmTargetPart.ALL.equals(targetPart)) {
      return Part.ALL;
    }
    if (AlarmTargetPart.UNDEFINED.equals(targetPart)) {
      throw new AlarmException(AlarmFailure.INVALID_ALARM_TARGET_TYPE);
    }
    return targetPart.toPart();
  }
}
