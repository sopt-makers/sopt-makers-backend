package org.sopt.makers.domain.playground.sopmodam.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.sopt.makers.domain.playground.sopmodam.SopmodamAssertions.assertFailure;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.sopt.makers.domain.playground.sopmodam.SopmodamUser;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamMemberType;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure;

class SopmodamMemberPolicyTest {

  private static final int ROUND_GENERATION = 37;

  private final SopmodamMemberPolicy memberPolicy = new SopmodamMemberPolicy();

  @Nested
  @DisplayName("사용자 유형 판별 - 활동 YB / OB")
  class ActiveMember {

    @Test
    @DisplayName("회차 기수에만 활동했으면 YB")
    void 회차_기수만_활동하면_YB() {
      assertThat(memberPolicy.resolveType(user(37, sopt(37)), ROUND_GENERATION))
          .isEqualTo(SopmodamMemberType.ACTIVE_YB);
    }

    @Test
    @DisplayName("이전 기수에 SOPT 활동이 있으면 OB")
    void 이전_기수_SOPT_활동이_있으면_OB() {
      assertThat(memberPolicy.resolveType(user(37, sopt(33), sopt(37)), ROUND_GENERATION))
          .isEqualTo(SopmodamMemberType.ACTIVE_OB);
    }

    @Test
    @DisplayName("바로 직전 기수 활동도 이전 활동으로 본다")
    void 직전_기수_활동도_OB() {
      assertThat(memberPolicy.resolveType(user(37, sopt(36), sopt(37)), ROUND_GENERATION))
          .isEqualTo(SopmodamMemberType.ACTIVE_OB);
    }

    @Test
    @DisplayName("이전 기수 활동이 메이커스뿐이면 YB")
    void 이전_활동이_메이커스뿐이면_YB() {
      assertThat(memberPolicy.resolveType(user(37, makers(36), sopt(37)), ROUND_GENERATION))
          .isEqualTo(SopmodamMemberType.ACTIVE_YB);
    }

    @Test
    @DisplayName("메이커스 초기 기수 번호(1~4)를 SOPT 기수와 비교하지 않는다")
    void 메이커스_초기_기수_번호는_비교하지_않는다() {
      assertThat(memberPolicy.resolveType(user(37, makers(2), sopt(37)), ROUND_GENERATION))
          .isEqualTo(SopmodamMemberType.ACTIVE_YB);
    }

    @Test
    @DisplayName("같은 기수에 SOPT 와 메이커스를 함께 해도 YB")
    void 같은_기수_SOPT_메이커스_병행은_YB() {
      assertThat(memberPolicy.resolveType(user(37, sopt(37), makers(37)), ROUND_GENERATION))
          .isEqualTo(SopmodamMemberType.ACTIVE_YB);
    }

    @Test
    @DisplayName("활동 이력이 비어 있어도 마지막 기수가 회차 기수면 YB")
    void 활동_이력이_비어있으면_YB() {
      assertThat(memberPolicy.resolveType(user(37), ROUND_GENERATION))
          .isEqualTo(SopmodamMemberType.ACTIVE_YB);
    }
  }

  @Nested
  @DisplayName("사용자 유형 판별 - 명예기수 / 대상 아님")
  class InactiveMember {

    @Test
    @DisplayName("마지막 기수가 회차 기수 바로 이전이면 명예기수")
    void 직전_기수까지_활동하면_명예기수() {
      assertThat(memberPolicy.resolveType(user(36, sopt(36)), ROUND_GENERATION))
          .isEqualTo(SopmodamMemberType.HONORARY);
    }

    @Test
    @DisplayName("여러 기수를 활동했어도 마지막 기수가 이전이면 명예기수")
    void 여러_기수_활동_후_졸업하면_명예기수() {
      assertThat(memberPolicy.resolveType(user(35, sopt(30), sopt(33), sopt(35)), ROUND_GENERATION))
          .isEqualTo(SopmodamMemberType.HONORARY);
    }

    @Test
    @DisplayName("마지막 기수가 회차 기수보다 뒤면 NOT_TARGET")
    void 회차_이후_기수는_NOT_TARGET() {
      assertThat(memberPolicy.resolveType(user(38, sopt(38)), ROUND_GENERATION))
          .isEqualTo(SopmodamMemberType.NOT_TARGET);
    }

    @Test
    @DisplayName("회차 기수에 활동했더라도 이후 기수까지 이어서 활동했으면 NOT_TARGET")
    void 회차_기수_활동_후_이어서_활동하면_NOT_TARGET() {
      assertThat(memberPolicy.resolveType(user(38, sopt(37), sopt(38)), ROUND_GENERATION))
          .isEqualTo(SopmodamMemberType.NOT_TARGET);
    }

    @Test
    @DisplayName("SOPT 활동이 없어 마지막 기수가 없으면 NOT_TARGET")
    void SOPT_활동이_없으면_NOT_TARGET() {
      assertThat(memberPolicy.resolveType(user(null, makers(37)), ROUND_GENERATION))
          .isEqualTo(SopmodamMemberType.NOT_TARGET);
    }
  }

  @Nested
  @DisplayName("기준 기수는 회차의 기수다")
  class RoundGenerationBase {

    @Test
    @DisplayName("같은 사용자라도 회차 기수에 따라 유형이 달라진다")
    void 회차_기수에_따라_유형이_달라진다() {
      SopmodamUser user = user(36, sopt(34), sopt(36));

      assertThat(memberPolicy.resolveType(user, 35)).isEqualTo(SopmodamMemberType.NOT_TARGET);
      assertThat(memberPolicy.resolveType(user, 36)).isEqualTo(SopmodamMemberType.ACTIVE_OB);
      assertThat(memberPolicy.resolveType(user, 37)).isEqualTo(SopmodamMemberType.HONORARY);
    }
  }

  @Nested
  @DisplayName("알림 대상")
  class NotificationTarget {

    @Test
    @DisplayName("투표 알림은 활동 YB·OB 만 대상이다")
    void 투표_알림_대상() {
      assertThat(memberPolicy.isVoteNotificationTarget(user(37, sopt(37)), ROUND_GENERATION))
          .isTrue();
      assertThat(memberPolicy.isVoteNotificationTarget(user(36, sopt(36)), ROUND_GENERATION))
          .isFalse();
    }

    @Test
    @DisplayName("경험담 알림은 활동 OB 와 34기 이후 명예기수만 대상이다")
    void 경험담_알림_대상() {
      assertThat(
              memberPolicy.isAnswerNotificationTarget(
                  user(37, sopt(35), sopt(37)), ROUND_GENERATION))
          .isTrue();
      assertThat(memberPolicy.isAnswerNotificationTarget(user(37, sopt(37)), ROUND_GENERATION))
          .isFalse();
      assertThat(memberPolicy.isAnswerNotificationTarget(user(34, sopt(34)), ROUND_GENERATION))
          .isTrue();
      assertThat(memberPolicy.isAnswerNotificationTarget(user(33, sopt(33)), ROUND_GENERATION))
          .isFalse();
    }
  }

  @Nested
  @DisplayName("권한 매트릭스")
  class Permission {

    @ParameterizedTest(name = "{0}: 투표 {1}, 답변 {2}")
    @DisplayName("유형별 투표·답변 가능 여부")
    @CsvSource({
      "ACTIVE_YB,  true,  false",
      "ACTIVE_OB,  true,  true",
      "HONORARY,   false, true",
      "NOT_TARGET, false, false",
    })
    void 유형별_권한(SopmodamMemberType memberType, boolean canVote, boolean canAnswer) {
      assertThat(memberType.isCanVote()).isEqualTo(canVote);
      assertThat(memberType.isCanAnswer()).isEqualTo(canAnswer);
    }

    @ParameterizedTest
    @DisplayName("활동 YB·OB 는 투표 권한 검증을 통과한다")
    @EnumSource(
        value = SopmodamMemberType.class,
        names = {"ACTIVE_YB", "ACTIVE_OB"})
    void 활동_기수는_투표_가능(SopmodamMemberType memberType) {
      assertThatCode(() -> memberPolicy.validateCanVote(memberType)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @DisplayName("명예기수·대상 아님은 투표 권한 검증에서 403")
    @EnumSource(
        value = SopmodamMemberType.class,
        names = {"HONORARY", "NOT_TARGET"})
    void 활동_기수가_아니면_투표_불가(SopmodamMemberType memberType) {
      assertFailure(
          () -> memberPolicy.validateCanVote(memberType), SopmodamFailure.VOTE_NOT_ALLOWED);
    }

    @ParameterizedTest
    @DisplayName("활동 OB·명예기수는 답변 권한 검증을 통과한다")
    @EnumSource(
        value = SopmodamMemberType.class,
        names = {"ACTIVE_OB", "HONORARY"})
    void 활동_OB와_명예기수는_답변_가능(SopmodamMemberType memberType) {
      assertThatCode(() -> memberPolicy.validateCanAnswer(memberType)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @DisplayName("활동 YB·대상 아님은 답변 권한 검증에서 403")
    @EnumSource(
        value = SopmodamMemberType.class,
        names = {"ACTIVE_YB", "NOT_TARGET"})
    void 답변_자격이_없으면_답변_불가(SopmodamMemberType memberType) {
      assertFailure(
          () -> memberPolicy.validateCanAnswer(memberType), SopmodamFailure.ANSWER_NOT_ALLOWED);
    }
  }

  private static SopmodamUser user(Integer lastGeneration, SopmodamUser.Activity... activities) {
    return new SopmodamUser(1L, lastGeneration, List.of(activities));
  }

  private static SopmodamUser.Activity sopt(int generation) {
    return new SopmodamUser.Activity(generation, true);
  }

  private static SopmodamUser.Activity makers(int generation) {
    return new SopmodamUser.Activity(generation, false);
  }
}
