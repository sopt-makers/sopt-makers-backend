package org.sopt.makers.storage.db.playground.sopmodam.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.playground.sopmodam.SopmodamAnswer;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestionVote;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamException;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure;
import org.sopt.makers.storage.support.SopmodamJpaTestConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@ContextConfiguration(classes = SopmodamJpaTestConfig.class)
@Import({
  SopmodamRoundRepositoryAdapter.class,
  SopmodamQuestionRepositoryAdapter.class,
  SopmodamVoteRepositoryAdapter.class,
  SopmodamAnswerRepositoryAdapter.class
})
class SopmodamRepositoryAdapterTest {

  private static final LocalDateTime VOTE_END_AT = LocalDateTime.of(2026, 10, 15, 0, 0);

  @Autowired private SopmodamRoundRepositoryAdapter rounds;
  @Autowired private SopmodamQuestionRepositoryAdapter questions;
  @Autowired private SopmodamVoteRepositoryAdapter votes;
  @Autowired private SopmodamAnswerRepositoryAdapter answers;
  @Autowired private TestEntityManager entityManager;

  @Test
  @DisplayName("답변 공개 마감 시각을 저장하고, 수정 때 null 로 지울 수 있다")
  void revealEndAt() {
    LocalDateTime revealEndAt = VOTE_END_AT.plusDays(30);
    SopmodamRound saved =
        rounds.save(
            SopmodamRound.create(
                37,
                "회차",
                VOTE_END_AT.minusDays(5),
                VOTE_END_AT,
                VOTE_END_AT.plusDays(20),
                revealEndAt));
    entityManager.flush();
    entityManager.clear();
    assertThat(rounds.findById(saved.id()).orElseThrow().revealEndAt()).isEqualTo(revealEndAt);

    rounds.update(
        saved.id(),
        saved.generation(),
        saved.eventName(),
        saved.voteStartAt(),
        saved.voteEndAt(),
        saved.answerEndAt(),
        null);
    entityManager.flush();
    entityManager.clear();

    assertThat(rounds.findById(saved.id()).orElseThrow().revealEndAt()).isNull();
  }

  @Test
  @DisplayName("최종 질문 조건부 저장은 이미 정해진 값을 덮어쓰지 않는다")
  void selectQuestionIfAbsent() {
    SopmodamRound round = round(VOTE_END_AT);
    List<SopmodamQuestion> saved = saveQuestions(round, "첫 질문", "둘째 질문");
    Long firstId = saved.get(0).id();
    Long secondId = saved.get(1).id();

    assertThat(rounds.selectQuestionIfAbsent(round.id(), firstId)).isTrue();
    questions.markSelected(round.id(), firstId);

    assertThat(rounds.selectQuestionIfAbsent(round.id(), secondId)).isFalse();
    assertThat(rounds.findById(round.id()).orElseThrow().selectedQuestionId()).isEqualTo(firstId);
    assertThat(questions.findAllByRoundId(round.id()))
        .extracting(SopmodamQuestion::isSelected)
        .containsExactly(true, false);
  }

  @Test
  @DisplayName("투표 수는 조건 없이 1씩 오른다")
  void increaseVoteCount() {
    SopmodamRound round = round(VOTE_END_AT);
    Long questionId = saveQuestions(round, "질문").getFirst().id();

    questions.increaseVoteCount(questionId);
    questions.increaseVoteCount(questionId);

    assertThat(questions.findById(questionId).orElseThrow().voteCount()).isEqualTo(2);
  }

  @Test
  @DisplayName("같은 회차에 다시 투표해 유니크 제약에 걸리면 ALREADY_VOTED")
  void duplicateVote() {
    SopmodamRound round = round(VOTE_END_AT);
    List<SopmodamQuestion> saved = saveQuestions(round, "첫 질문", "둘째 질문");
    votes.save(SopmodamQuestionVote.create(round.id(), saved.get(0).id(), 100L));

    assertThatThrownBy(
            () -> votes.save(SopmodamQuestionVote.create(round.id(), saved.get(1).id(), 100L)))
        .isInstanceOf(SopmodamException.class)
        .extracting(exception -> ((SopmodamException) exception).getError())
        .isEqualTo(SopmodamFailure.ALREADY_VOTED);
  }

  @Test
  @DisplayName("같은 질문에 다시 답변해 유니크 제약에 걸리면 ALREADY_ANSWERED")
  void duplicateAnswer() {
    SopmodamRound round = round(VOTE_END_AT);
    Long questionId = saveQuestions(round, "질문").getFirst().id();
    answers.save(SopmodamAnswer.create(questionId, 100L, "첫 답변"));

    assertThatThrownBy(() -> answers.save(SopmodamAnswer.create(questionId, 100L, "둘째 답변")))
        .isInstanceOf(SopmodamException.class)
        .extracting(exception -> ((SopmodamException) exception).getError())
        .isEqualTo(SopmodamFailure.ALREADY_ANSWERED);
  }

  @Test
  @DisplayName("유니크 제약이 아닌 위반은 그대로 다시 던진다")
  void otherViolationIsRethrown() {
    SopmodamRound round = round(VOTE_END_AT);
    Long questionId = saveQuestions(round, "질문").getFirst().id();

    assertThatThrownBy(() -> answers.save(SopmodamAnswer.create(questionId, 100L, null)))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  @DisplayName("답변 조회는 질문을 거쳐 회차 단위로 묶인다")
  void answersAreScopedByRound() {
    SopmodamRound round = round(VOTE_END_AT);
    SopmodamRound otherRound = round(VOTE_END_AT.plusMonths(2));
    Long questionId = saveQuestions(round, "질문").getFirst().id();
    Long otherQuestionId = saveQuestions(otherRound, "다른 질문").getFirst().id();
    SopmodamAnswer first = answers.save(SopmodamAnswer.create(questionId, 100L, "첫 답변"));
    answers.save(SopmodamAnswer.create(questionId, 200L, "둘째 답변"));
    answers.save(SopmodamAnswer.create(otherQuestionId, 100L, "다른 회차 답변"));

    assertThat(answers.countByRoundId(round.id())).isEqualTo(2);
    assertThat(answers.findMemberIdsByRoundId(round.id())).containsExactlyInAnyOrder(100L, 200L);
    assertThat(answers.existsByRoundIdAndMemberId(otherRound.id(), 200L)).isFalse();
    assertThat(answers.findByRoundIdAndMemberId(round.id(), 100L))
        .map(SopmodamAnswer::id)
        .contains(first.id());
    assertThat(answers.findAllByRoundId(round.id()))
        .extracting(SopmodamAnswer::content)
        .containsExactly("첫 답변", "둘째 답변");
  }

  @Test
  @DisplayName("답변을 수정하면 내용과 수정 시각이 바뀐다")
  void updateAnswer() {
    SopmodamRound round = round(VOTE_END_AT);
    Long questionId = saveQuestions(round, "질문").getFirst().id();
    SopmodamAnswer saved = answers.save(SopmodamAnswer.create(questionId, 100L, "처음"));

    SopmodamAnswer updated = answers.updateContent(saved.id(), "수정");

    assertThat(updated.content()).isEqualTo("수정");
    assertThat(updated.createdAt()).isEqualTo(saved.createdAt());
    assertThat(updated.updatedAt()).isAfterOrEqualTo(saved.updatedAt());
  }

  @Test
  @DisplayName("[voteStartAt, answerEndAt) 구간이 맞닿기만 하면 겹치지 않는다")
  void overlapping() {
    SopmodamRound round = round(VOTE_END_AT);

    assertThat(rounds.existsOverlapping(round.answerEndAt(), round.answerEndAt().plusDays(10)))
        .isFalse();
    assertThat(
            rounds.existsOverlapping(
                round.answerEndAt().minusSeconds(1), round.answerEndAt().plusDays(10)))
        .isTrue();
    assertThat(rounds.existsOverlappingExcept(round.id(), round.voteStartAt(), round.answerEndAt()))
        .isFalse();
  }

  private SopmodamRound round(LocalDateTime voteEndAt) {
    return rounds.save(
        SopmodamRound.create(
            37, "회차", voteEndAt.minusDays(5), voteEndAt, voteEndAt.plusDays(20), null));
  }

  private List<SopmodamQuestion> saveQuestions(SopmodamRound round, String... contents) {
    return questions.saveAll(
        Arrays.stream(contents)
            .map(content -> SopmodamQuestion.create(round.id(), content))
            .toList());
  }
}
