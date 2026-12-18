package org.sopt.makers.storage.db.playground.sopmodam.adapter;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamException;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamQuestionRepositoryPort;
import org.sopt.makers.storage.db.playground.sopmodam.entity.SopmodamQuestionEntity;
import org.sopt.makers.storage.db.playground.sopmodam.repository.SopmodamQuestionJpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class SopmodamQuestionRepositoryAdapter implements SopmodamQuestionRepositoryPort {

  private final SopmodamQuestionJpaRepository questionJpaRepository;

  @Override
  @Transactional
  public List<SopmodamQuestion> saveAll(List<SopmodamQuestion> questions) {
    return questionJpaRepository
        .saveAll(questions.stream().map(SopmodamQuestionEntity::from).toList())
        .stream()
        .map(SopmodamQuestionEntity::toDomain)
        .toList();
  }

  @Override
  public List<SopmodamQuestion> findAllByRoundId(Long roundId) {
    return questionJpaRepository.findAllByRoundIdOrderByIdAsc(roundId).stream()
        .map(SopmodamQuestionEntity::toDomain)
        .toList();
  }

  @Override
  public Optional<SopmodamQuestion> findById(Long questionId) {
    return questionJpaRepository.findById(questionId).map(SopmodamQuestionEntity::toDomain);
  }

  @Override
  public Optional<SopmodamQuestion> findByIdAndRoundId(Long questionId, Long roundId) {
    return questionJpaRepository
        .findByIdAndRoundId(questionId, roundId)
        .map(SopmodamQuestionEntity::toDomain);
  }

  @Override
  @Transactional
  public void updateContent(Long questionId, String content) {
    questionJpaRepository
        .findById(questionId)
        .orElseThrow(() -> new SopmodamException(SopmodamFailure.NOT_FOUND_QUESTION))
        .updateContent(content);
  }

  @Override
  @Transactional
  public void deleteById(Long questionId) {
    questionJpaRepository.deleteById(questionId);
  }

  @Override
  @Transactional
  public void increaseVoteCount(Long questionId) {
    questionJpaRepository.increaseVoteCount(questionId);
  }

  @Override
  @Transactional
  public void markSelected(Long roundId, Long questionId) {
    questionJpaRepository.markSelected(roundId, questionId);
  }
}
