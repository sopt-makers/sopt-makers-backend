package org.sopt.makers.domain.playground.sopmodam.port;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;

public interface SopmodamRoundRepositoryPort {

  SopmodamRound save(SopmodamRound round);

  Optional<SopmodamRound> findById(Long roundId);

  Optional<SopmodamRound> findByIdForUpdate(Long roundId);

  List<SopmodamRound> findAllOrderByVoteStartAtDesc();

  Optional<SopmodamRound> findCurrent(LocalDateTime now);

  // [voteStartAt, answerEndAt) 반열린 구간끼리 겹치는지 확인한다
  boolean existsOverlapping(LocalDateTime voteStartAt, LocalDateTime answerEndAt);

  boolean existsOverlappingExcept(
      Long roundId, LocalDateTime voteStartAt, LocalDateTime answerEndAt);

  void update(
      Long roundId,
      Integer generation,
      String eventName,
      LocalDateTime voteStartAt,
      LocalDateTime voteEndAt,
      LocalDateTime answerEndAt,
      LocalDateTime revealEndAt);

  void updateSelectedQuestion(Long roundId, Long questionId);

  boolean selectQuestionIfAbsent(Long roundId, Long questionId);
}
