package org.sopt.makers.storage.db.playground.sopmodam.adapter;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestionVote;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamException;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamVoteRepositoryPort;
import org.sopt.makers.storage.db.playground.common.ConstraintViolations;
import org.sopt.makers.storage.db.playground.sopmodam.entity.SopmodamQuestionVoteEntity;
import org.sopt.makers.storage.db.playground.sopmodam.repository.SopmodamQuestionVoteJpaRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class SopmodamVoteRepositoryAdapter implements SopmodamVoteRepositoryPort {

  private final SopmodamQuestionVoteJpaRepository voteJpaRepository;

  @Override
  @Transactional
  public void save(SopmodamQuestionVote vote) {
    try {
      voteJpaRepository.saveAndFlush(SopmodamQuestionVoteEntity.from(vote));
    } catch (DataIntegrityViolationException exception) {
      if (ConstraintViolations.isViolated(
          exception, SopmodamQuestionVoteEntity.ROUND_MEMBER_UNIQUE_CONSTRAINT)) {
        throw new SopmodamException(SopmodamFailure.ALREADY_VOTED);
      }
      throw exception;
    }
  }

  @Override
  public boolean existsByRoundIdAndMemberId(Long roundId, Long memberId) {
    return voteJpaRepository.existsByRoundIdAndMemberId(roundId, memberId);
  }

  @Override
  public Optional<Long> findVotedQuestionId(Long roundId, Long memberId) {
    return voteJpaRepository.findQuestionIdByRoundIdAndMemberId(roundId, memberId);
  }

  @Override
  public List<Long> findMemberIdsByRoundId(Long roundId) {
    return voteJpaRepository.findMemberIdsByRoundId(roundId);
  }
}
