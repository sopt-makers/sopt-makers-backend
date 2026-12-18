package org.sopt.makers.domain.playground.sopmodam.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.playground.sopmodam.SopmodamUser;
import org.sopt.makers.domain.playground.sopmodam.SopmodamWriter;
import org.sopt.makers.domain.user.port.PlaygroundSopmodamUserPort;
import org.sopt.makers.domain.user.port.PlaygroundSopmodamUserPort.ActivityInfo;
import org.sopt.makers.domain.user.port.PlaygroundSopmodamUserPort.UserInfo;

class SopmodamUserAdapterTest {

  private final PlaygroundSopmodamUserPort userPort = mock(PlaygroundSopmodamUserPort.class);
  private final SopmodamUserAdapter adapter = new SopmodamUserAdapter(userPort);

  @Test
  @DisplayName("마지막 기수는 SOPT 활동 중 가장 큰 기수다")
  void lastGenerationIsLatestSoptGeneration() {
    when(userPort.findUserById(1L))
        .thenReturn(
            Optional.of(
                user(1L, sopt(35, "서버"), new ActivityInfo(37, false, "백엔드"), sopt(36, "웹"))));

    SopmodamUser user = adapter.findUser(1L).orElseThrow();

    assertThat(user.lastGeneration()).isEqualTo(36);
    assertThat(user.activities()).hasSize(3);
  }

  @Test
  @DisplayName("SOPT 활동이 없으면 마지막 기수는 null")
  void lastGenerationIsNullWithoutSoptActivity() {
    when(userPort.findUserById(1L))
        .thenReturn(Optional.of(user(1L, new ActivityInfo(3, false, "백엔드"))));

    assertThat(adapter.findUser(1L).orElseThrow().lastGeneration()).isNull();
  }

  @Test
  @DisplayName("작성자는 메이커스 1~4기를 SOPT 31~34기로 맞춰 가장 최근 활동을 고른다")
  void writerUsesNormalizedLatestActivity() {
    when(userPort.findAllByIds(List.of(1L, 2L)))
        .thenReturn(
            List.of(
                user(1L, sopt(32, "서버"), new ActivityInfo(3, false, "백엔드")),
                user(2L, sopt(34, "기획"), new ActivityInfo(3, false, "PM"))));

    Map<Long, SopmodamWriter> writers = adapter.getWriters(List.of(1L, 2L));

    assertThat(writers.get(1L).generation()).isEqualTo(3);
    assertThat(writers.get(1L).part()).isEqualTo("백엔드");
    assertThat(writers.get(2L).generation()).isEqualTo(34);
    assertThat(writers.get(2L).part()).isEqualTo("기획");
  }

  @Test
  @DisplayName("활동이 없는 작성자는 기수와 파트가 null")
  void writerWithoutActivity() {
    when(userPort.findAllByIds(List.of(1L))).thenReturn(List.of(user(1L)));

    SopmodamWriter writer = adapter.getWriters(List.of(1L)).get(1L);

    assertThat(writer.name()).isEqualTo("이름1");
    assertThat(writer.generation()).isNull();
    assertThat(writer.part()).isNull();
  }

  @Test
  @DisplayName("조회할 작성자가 없으면 사용자 Port 를 호출하지 않는다")
  void emptyWriters() {
    assertThat(adapter.getWriters(List.of())).isEmpty();
    verifyNoInteractions(userPort);
  }

  private static UserInfo user(Long id, ActivityInfo... activities) {
    return new UserInfo(id, "이름" + id, null, List.of(activities));
  }

  private static ActivityInfo sopt(int generation, String part) {
    return new ActivityInfo(generation, true, part);
  }
}
