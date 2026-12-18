package org.sopt.makers.domain.playground.sopmodam.service;

import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.FINAL_QUESTION_NOT_SELECTED;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.NOT_FOUND_QUESTION;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.NOT_FOUND_QUESTION_IN_ROUND;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.NOT_FOUND_ROUND;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.NOT_FOUND_USER;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.playground.sopmodam.SopmodamAnswer;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.SopmodamUser;
import org.sopt.makers.domain.playground.sopmodam.SopmodamWriter;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamException;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamAnswerRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamQuestionRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamRoundRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamUserPort;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SopmodamReader {

  private final SopmodamRoundRepositoryPort roundRepositoryPort;
  private final SopmodamQuestionRepositoryPort questionRepositoryPort;
  private final SopmodamAnswerRepositoryPort answerRepositoryPort;
  private final SopmodamUserPort userPort;

  public SopmodamRound getRound(Long roundId) {
    return roundRepositoryPort
        .findById(roundId)
        .orElseThrow(() -> new SopmodamException(NOT_FOUND_ROUND));
  }

  // 최종 질문 변경과 답변 저장은 이 회차 행 잠금으로 직렬화해, 바뀌기 전 질문에 답변이 남지 않게 한다
  public SopmodamRound getRoundForUpdate(Long roundId) {
    return roundRepositoryPort
        .findByIdForUpdate(roundId)
        .orElseThrow(() -> new SopmodamException(NOT_FOUND_ROUND));
  }

  public SopmodamQuestion getQuestion(Long questionId) {
    return questionRepositoryPort
        .findById(questionId)
        .orElseThrow(() -> new SopmodamException(NOT_FOUND_QUESTION));
  }

  public SopmodamQuestion getQuestionInRound(Long questionId, Long roundId) {
    return questionRepositoryPort
        .findByIdAndRoundId(questionId, roundId)
        .orElseThrow(() -> new SopmodamException(NOT_FOUND_QUESTION_IN_ROUND));
  }

  public Optional<SopmodamQuestion> findFinalQuestion(SopmodamRound round) {
    if (!round.hasSelectedQuestion()) {
      return Optional.empty();
    }
    return questionRepositoryPort.findByIdAndRoundId(round.selectedQuestionId(), round.id());
  }

  public SopmodamQuestion getSelectedQuestion(SopmodamRound round) {
    return findFinalQuestion(round)
        .orElseThrow(() -> new SopmodamException(FINAL_QUESTION_NOT_SELECTED));
  }

  public SopmodamUser getUser(Long userId) {
    return userPort.findUser(userId).orElseThrow(() -> new SopmodamException(NOT_FOUND_USER));
  }

  public SopmodamAnswerList getAnswerList(SopmodamRound round) {
    SopmodamQuestion selectedQuestion = getSelectedQuestion(round);
    List<SopmodamAnswer> answers = answerRepositoryPort.findAllByRoundId(round.id());

    List<Long> memberIds = answers.stream().map(SopmodamAnswer::memberId).distinct().toList();
    Map<Long, SopmodamWriter> writers = userPort.getWriters(memberIds);

    List<SopmodamAnswerList.Item> items =
        answers.stream()
            .map(answer -> new SopmodamAnswerList.Item(answer, writers.get(answer.memberId())))
            .toList();
    return new SopmodamAnswerList(round.id(), round.eventName(), selectedQuestion, items);
  }
}
