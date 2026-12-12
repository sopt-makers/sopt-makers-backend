package org.sopt.makers.storage.db.playground.sopmodam.adapter;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.playground.sopmodam.SopmodamAnswer;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamException;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamAnswerRepositoryPort;
import org.sopt.makers.storage.db.playground.common.ConstraintViolations;
import org.sopt.makers.storage.db.playground.sopmodam.entity.SopmodamAnswerEntity;
import org.sopt.makers.storage.db.playground.sopmodam.repository.SopmodamAnswerJpaRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class SopmodamAnswerRepositoryAdapter implements SopmodamAnswerRepositoryPort {

  private final SopmodamAnswerJpaRepository answerJpaRepository;

  @Override
  @Transactional
  public SopmodamAnswer save(SopmodamAnswer answer) {
    try {
      return answerJpaRepository.saveAndFlush(SopmodamAnswerEntity.from(answer)).toDomain();
    } catch (DataIntegrityViolationException exception) {
      if (ConstraintViolations.isViolated(
          exception, SopmodamAnswerEntity.QUESTION_MEMBER_UNIQUE_CONSTRAINT)) {
        throw new SopmodamException(SopmodamFailure.ALREADY_ANSWERED);
      }
      throw exception;
    }
  }

  @Override
  @Transactional
  public SopmodamAnswer updateContent(Long answerId, String content) {
    SopmodamAnswerEntity entity =
        answerJpaRepository
            .findById(answerId)
            .orElseThrow(() -> new SopmodamException(SopmodamFailure.NOT_FOUND_ANSWER));
    entity.updateContent(content);
    return answerJpaRepository.saveAndFlush(entity).toDomain();
  }

  @Override
  public Optional<SopmodamAnswer> findById(Long answerId) {
    return answerJpaRepository.findById(answerId).map(SopmodamAnswerEntity::toDomain);
  }

  @Override
  public Optional<SopmodamAnswer> findByRoundIdAndMemberId(Long roundId, Long memberId) {
    return answerJpaRepository
        .findByRoundIdAndMemberId(roundId, memberId)
        .map(SopmodamAnswerEntity::toDomain);
  }

  @Override
  public boolean existsByQuestionIdAndMemberId(Long questionId, Long memberId) {
    return answerJpaRepository.existsByQuestionIdAndMemberId(questionId, memberId);
  }

  @Override
  public boolean existsByRoundIdAndMemberId(Long roundId, Long memberId) {
    return answerJpaRepository.existsByRoundIdAndMemberId(roundId, memberId);
  }

  @Override
  public long countByRoundId(Long roundId) {
    return answerJpaRepository.countByRoundId(roundId);
  }

  @Override
  public List<SopmodamAnswer> findAllByRoundId(Long roundId) {
    return answerJpaRepository.findAllByRoundIdOrderByUpdatedAtAscIdAsc(roundId).stream()
        .map(SopmodamAnswerEntity::toDomain)
        .toList();
  }

  @Override
  public List<Long> findMemberIdsByRoundId(Long roundId) {
    return answerJpaRepository.findMemberIdsByRoundId(roundId);
  }
}
