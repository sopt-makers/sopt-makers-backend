package org.sopt.makers.domain.playground.sopmodam.port;

import java.util.List;
import java.util.Optional;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;

public interface SopmodamQuestionRepositoryPort {

  List<SopmodamQuestion> saveAll(List<SopmodamQuestion> questions);

  List<SopmodamQuestion> findAllByRoundId(Long roundId);

  Optional<SopmodamQuestion> findById(Long questionId);

  Optional<SopmodamQuestion> findByIdAndRoundId(Long questionId, Long roundId);

  void updateContent(Long questionId, String content);

  void deleteById(Long questionId);

  void increaseVoteCount(Long questionId);

  void markSelected(Long roundId, Long questionId);
}
