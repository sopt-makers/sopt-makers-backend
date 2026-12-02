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

/** 발송 대상을 사용자 ID 목록으로 푼다. 결과는 alarms.targets에 저장되고, 공지 상세의 수신자 확인에도 쓰인다. */
@Component
@RequiredArgsConstructor
public class AlarmTargetResolver {

  private final AlarmMemberQueryPort alarmMemberQueryPort;

  /**
   * @param activeGeneration 활동 회원(ACTIVE)을 찾을 기수. 일반 알림은 요청 기수, 공식 공지는 현재 기수를 넘긴다
   * @throws AlarmException 활동 회원 대상인데 파트가 없거나 파트로 바꿀 수 없는 값일 때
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
    // 파트가 비었을 때 전원으로 보내지 않는다. 공식 공지는 요청 단계에서 비운 파트를 ALL로 채운다.
    if (targetPart == null || AlarmTargetPart.UNDEFINED.equals(targetPart)) {
      throw new AlarmException(AlarmFailure.INVALID_ALARM_TARGET_TYPE);
    }
    if (AlarmTargetPart.ALL.equals(targetPart)) {
      return Part.ALL;
    }
    return targetPart.toPart();
  }
}
