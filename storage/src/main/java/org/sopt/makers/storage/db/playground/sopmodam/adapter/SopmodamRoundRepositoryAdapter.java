package org.sopt.makers.storage.db.playground.sopmodam.adapter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamException;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamRoundRepositoryPort;
import org.sopt.makers.storage.db.playground.sopmodam.entity.SopmodamRoundEntity;
import org.sopt.makers.storage.db.playground.sopmodam.repository.SopmodamRoundJpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class SopmodamRoundRepositoryAdapter implements SopmodamRoundRepositoryPort {

  private final SopmodamRoundJpaRepository roundJpaRepository;

  @Override
  @Transactional
  public SopmodamRound save(SopmodamRound round) {
    return roundJpaRepository.save(SopmodamRoundEntity.from(round)).toDomain();
  }

  @Override
  public Optional<SopmodamRound> findById(Long roundId) {
    return roundJpaRepository.findById(roundId).map(SopmodamRoundEntity::toDomain);
  }

  @Override
  public Optional<SopmodamRound> findByIdForUpdate(Long roundId) {
    return roundJpaRepository.findByIdForUpdate(roundId).map(SopmodamRoundEntity::toDomain);
  }

  @Override
  public List<SopmodamRound> findAllOrderByVoteStartAtDesc() {
    return roundJpaRepository.findAllByOrderByVoteStartAtDesc().stream()
        .map(SopmodamRoundEntity::toDomain)
        .toList();
  }

  @Override
  public Optional<SopmodamRound> findCurrent(LocalDateTime now) {
    return roundJpaRepository
        .findFirstByVoteStartAtLessThanEqualOrderByVoteStartAtDesc(now)
        .map(SopmodamRoundEntity::toDomain);
  }

  @Override
  public boolean existsOverlapping(LocalDateTime voteStartAt, LocalDateTime answerEndAt) {
    return roundJpaRepository.existsOverlapping(voteStartAt, answerEndAt);
  }

  @Override
  public boolean existsOverlappingExcept(
      Long roundId, LocalDateTime voteStartAt, LocalDateTime answerEndAt) {
    return roundJpaRepository.existsOverlappingExcept(roundId, voteStartAt, answerEndAt);
  }

  @Override
  @Transactional
  public void update(
      Long roundId,
      Integer generation,
      String eventName,
      LocalDateTime voteStartAt,
      LocalDateTime voteEndAt,
      LocalDateTime answerEndAt,
      LocalDateTime revealEndAt) {
    getEntity(roundId)
        .update(generation, eventName, voteStartAt, voteEndAt, answerEndAt, revealEndAt);
  }

  @Override
  @Transactional
  public void updateSelectedQuestion(Long roundId, Long questionId) {
    getEntity(roundId).selectQuestion(questionId);
  }

  @Override
  @Transactional
  public boolean selectQuestionIfAbsent(Long roundId, Long questionId) {
    return roundJpaRepository.selectQuestionIfAbsent(roundId, questionId) == 1;
  }

  private SopmodamRoundEntity getEntity(Long roundId) {
    return roundJpaRepository
        .findById(roundId)
        .orElseThrow(() -> new SopmodamException(SopmodamFailure.NOT_FOUND_ROUND));
  }
}
