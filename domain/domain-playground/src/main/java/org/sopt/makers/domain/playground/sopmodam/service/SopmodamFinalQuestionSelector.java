package org.sopt.makers.domain.playground.sopmodam.service;

import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamQuestionRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamRoundRepositoryPort;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SopmodamFinalQuestionSelector {

  private final SopmodamRoundRepositoryPort roundRepositoryPort;
  private final SopmodamQuestionRepositoryPort questionRepositoryPort;
  private final SopmodamReader reader;

  // 동률이면 선정하지 않는다. 동시 요청이 선정값을 덮어쓰지 않도록 조건부 UPDATE 후 다시 읽는다
  public SopmodamRound selectIfAbsent(SopmodamRound round, LocalDateTime now) {
    if (now.isBefore(round.voteEndAt()) || round.hasSelectedQuestion()) {
      return round;
    }

    List<SopmodamQuestion> questions = questionRepositoryPort.findAllByRoundId(round.id());
    int maxVotes = questions.stream().mapToInt(SopmodamQuestion::voteCount).max().orElse(0);
    List<SopmodamQuestion> topQuestions =
        questions.stream().filter(question -> question.voteCount() == maxVotes).toList();

    if (topQuestions.size() == 1) {
      Long questionId = topQuestions.getFirst().id();
      if (roundRepositoryPort.selectQuestionIfAbsent(round.id(), questionId)) {
        questionRepositoryPort.markSelected(round.id(), questionId);
      }
    }
    return reader.getRound(round.id());
  }
}
