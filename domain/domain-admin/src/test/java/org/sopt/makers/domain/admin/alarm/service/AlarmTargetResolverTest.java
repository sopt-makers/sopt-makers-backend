package org.sopt.makers.domain.admin.alarm.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.core.type.Part;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.alarm.AlarmTargetPart;
import org.sopt.makers.domain.admin.alarm.exception.AlarmException;
import org.sopt.makers.domain.admin.alarm.port.AlarmMemberQueryPort;

class AlarmTargetResolverTest {

  private final AlarmMemberQueryPort memberPort = mock(AlarmMemberQueryPort.class);
  private final AlarmTargetResolver resolver = new AlarmTargetResolver(memberPort);

  @Test
  @DisplayName("CSV는 받은 대상을 그대로 쓴다")
  void keepsCsvTargets() {
    assertThat(resolver.resolveTargetIds(AlarmTarget.partialForCsv(37, List.of("1", "2")), 37))
        .containsExactly("1", "2");
    verifyNoInteractions(memberPort);
  }

  @Test
  @DisplayName("전체 회원은 모든 사용자 ID를 문자열로 푼다")
  void resolvesAll() {
    when(memberPort.findAllUserIds()).thenReturn(Arrays.asList(1L, null, 3L));

    assertThat(resolver.resolveTargetIds(AlarmTarget.all(37), 37)).containsExactly("1", "3");
  }

  @Test
  @DisplayName("활동 회원은 넘겨받은 기수와 파트로 찾는다. 파트 ALL은 전체 파트다")
  void resolvesActiveByGenerationAndPart() {
    when(memberPort.findActiveUserIdsByGenerationAndPart(38, Part.SERVER)).thenReturn(List.of(5L));
    when(memberPort.findActiveUserIdsByGenerationAndPart(38, Part.ALL)).thenReturn(List.of(5L, 6L));

    assertThat(
            resolver.resolveTargetIds(
                AlarmTarget.partialForActive(37, AlarmTargetPart.SERVER, null), 38))
        .containsExactly("5");
    assertThat(
            resolver.resolveTargetIds(
                AlarmTarget.partialForActive(37, AlarmTargetPart.ALL, null), 38))
        .containsExactly("5", "6");
  }

  @Test
  @DisplayName("활동 회원인데 파트가 비었거나 UNDEFINED면 전원에게 보내지 않고 거절한다")
  void rejectsMissingPart() {
    assertThatThrownBy(
            () -> resolver.resolveTargetIds(AlarmTarget.partialForActive(37, null, null), 37))
        .isInstanceOf(AlarmException.class);
    assertThatThrownBy(
            () ->
                resolver.resolveTargetIds(
                    AlarmTarget.partialForActive(37, AlarmTargetPart.UNDEFINED, null), 37))
        .isInstanceOf(AlarmException.class);
    verifyNoInteractions(memberPort);
  }
}
