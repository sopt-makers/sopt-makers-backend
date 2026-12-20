package org.sopt.makers.domain.playground.sopmodam.service;

import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.ALREADY_REVEALED;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.ANSWER_EXISTS;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.OVERLAPPING_ROUND;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.VOTE_NOT_ENDED;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.SopmodamUser;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamNotificationTargetType;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamPhase;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamException;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamAnswerRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamQuestionRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamRoundRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamUserPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamVoteRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SopmodamAdminService {

  private static final ZoneId KST = ZoneId.of("Asia/Seoul");

  private final SopmodamRoundRepositoryPort roundRepositoryPort;
  private final SopmodamQuestionRepositoryPort questionRepositoryPort;
  private final SopmodamVoteRepositoryPort voteRepositoryPort;
  private final SopmodamAnswerRepositoryPort answerRepositoryPort;
  private final SopmodamUserPort userPort;
  private final SopmodamReader reader;
  private final SopmodamFinalQuestionSelector finalQuestionSelector;
  private final SopmodamMemberPolicy memberPolicy;
  private final SopmodamRoundPolicy roundPolicy;
  private final Clock clock;

  @Transactional
  public SopmodamRoundDetail createRound(SopmodamRoundCommand command, List<String> questions) {
    LocalDateTime now = now();
    roundPolicy.validateScheduleOrder(
        command.voteStartAt(), command.voteEndAt(), command.answerEndAt());
    roundPolicy.validateRevealEnd(command.answerEndAt(), command.revealEndAt());
    if (roundRepositoryPort.existsOverlapping(command.voteStartAt(), command.answerEndAt())) {
      throw new SopmodamException(OVERLAPPING_ROUND);
    }

    SopmodamRound round =
        roundRepositoryPort.save(
            SopmodamRound.create(
                command.generation(),
                command.eventName(),
                command.voteStartAt(),
                command.voteEndAt(),
                command.answerEndAt(),
                command.revealEndAt()));
    saveQuestions(round.id(), questions);
    return buildRoundDetail(round, now);
  }

  @Transactional(readOnly = true)
  public List<SopmodamRoundSummary> getRounds() {
    LocalDateTime now = now();
    return roundRepositoryPort.findAllOrderByVoteStartAtDesc().stream()
        .map(round -> new SopmodamRoundSummary(round, round.phaseAt(now)))
        .toList();
  }

  @Transactional
  public SopmodamRoundDetail getRound(Long roundId) {
    return buildRoundDetail(reader.getRound(roundId), now());
  }

  @Transactional
  public SopmodamRoundDetail selectQuestion(Long roundId, Long questionId) {
    LocalDateTime now = now();
    SopmodamRound round = reader.getRoundForUpdate(roundId);

    SopmodamPhase phase = round.phaseAt(now);
    if (!phase.isVoteEnded()) {
      throw new SopmodamException(VOTE_NOT_ENDED);
    }
    if (phase == SopmodamPhase.REVEALED) {
      throw new SopmodamException(ALREADY_REVEALED);
    }
    if (answerRepositoryPort.countByRoundId(roundId) > 0) {
      throw new SopmodamException(ANSWER_EXISTS);
    }

    SopmodamQuestion target = reader.getQuestionInRound(questionId, roundId);
    questionRepositoryPort.markSelected(roundId, target.id());
    roundRepositoryPort.updateSelectedQuestion(roundId, target.id());
    return buildRoundDetail(reader.getRound(roundId), now);
  }

  @Transactional
  public SopmodamRoundDetail updateRound(Long roundId, SopmodamRoundCommand command) {
    LocalDateTime now = now();
    SopmodamRound round = reader.getRound(roundId);
    roundPolicy.validateScheduleOrder(
        command.voteStartAt(), command.voteEndAt(), command.answerEndAt());
    roundPolicy.validateRevealEnd(command.answerEndAt(), command.revealEndAt());
    roundPolicy.validateScheduleChange(round, command.voteStartAt(), command.voteEndAt(), now);
    if (roundRepositoryPort.existsOverlappingExcept(
        roundId, command.voteStartAt(), command.answerEndAt())) {
      throw new SopmodamException(OVERLAPPING_ROUND);
    }

    roundRepositoryPort.update(
        roundId,
        command.generation(),
        command.eventName(),
        command.voteStartAt(),
        command.voteEndAt(),
        command.answerEndAt(),
        command.revealEndAt());
    return buildRoundDetail(reader.getRound(roundId), now);
  }

  @Transactional
  public SopmodamRoundDetail addQuestion(Long roundId, String content) {
    LocalDateTime now = now();
    SopmodamRound round = reader.getRound(roundId);
    roundPolicy.validateQuestionEditable(round, now);

    saveQuestions(roundId, List.of(content));
    return buildRoundDetail(round, now);
  }

  @Transactional
  public SopmodamRoundDetail updateQuestion(Long questionId, String content) {
    LocalDateTime now = now();
    SopmodamQuestion question = reader.getQuestion(questionId);
    SopmodamRound round = reader.getRound(question.roundId());
    roundPolicy.validateQuestionEditable(round, now);

    questionRepositoryPort.updateContent(questionId, content);
    return buildRoundDetail(round, now);
  }

  @Transactional
  public SopmodamRoundDetail deleteQuestion(Long questionId) {
    LocalDateTime now = now();
    SopmodamQuestion question = reader.getQuestion(questionId);
    SopmodamRound round = reader.getRound(question.roundId());
    roundPolicy.validateQuestionEditable(round, now);

    questionRepositoryPort.deleteById(questionId);
    return buildRoundDetail(round, now);
  }

  @Transactional
  public SopmodamAnswerList getAnswers(Long roundId) {
    SopmodamRound round = reader.getRound(roundId);
    return reader.getAnswerList(finalQuestionSelector.selectIfAbsent(round, now()));
  }

  @Transactional(readOnly = true)
  public List<Long> getNotificationTargetIds(Long roundId, SopmodamNotificationTargetType type) {
    SopmodamRound round = reader.getRound(roundId);
    roundPolicy.validateNotificationTargetPhase(round, type, now());

    Set<Long> targetIds =
        switch (type) {
          case NOT_VOTED ->
              exclude(findVoteTargetIds(round), voteRepositoryPort.findMemberIdsByRoundId(roundId));
          case ANSWER_TARGET -> findAnswerTargetIds(round);
          case NOT_ANSWERED ->
              exclude(
                  findAnswerTargetIds(round), answerRepositoryPort.findMemberIdsByRoundId(roundId));
        };
    return targetIds.stream().sorted().toList();
  }

  private void saveQuestions(Long roundId, List<String> contents) {
    questionRepositoryPort.saveAll(
        contents.stream().map(content -> SopmodamQuestion.create(roundId, content)).toList());
  }

  private SopmodamRoundDetail buildRoundDetail(SopmodamRound round, LocalDateTime now) {
    SopmodamRound selected = finalQuestionSelector.selectIfAbsent(round, now);
    SopmodamPhase phase = selected.phaseAt(now);
    List<SopmodamQuestion> questions = questionRepositoryPort.findAllByRoundId(selected.id());
    int totalVoteCount = questions.stream().mapToInt(SopmodamQuestion::voteCount).sum();
    long answerCount = answerRepositoryPort.countByRoundId(selected.id());
    boolean needsSelection = phase.isVoteEnded() && !selected.hasSelectedQuestion();

    return new SopmodamRoundDetail(
        selected, phase, totalVoteCount, answerCount, needsSelection, questions);
  }

  private Set<Long> findVoteTargetIds(SopmodamRound round) {
    int generation = round.generation();
    return userPort.findAllBySoptGeneration(generation).stream()
        .filter(user -> memberPolicy.isVoteNotificationTarget(user, generation))
        .map(SopmodamUser::userId)
        .collect(Collectors.toSet());
  }

  private Set<Long> findAnswerTargetIds(SopmodamRound round) {
    int generation = round.generation();
    return IntStream.rangeClosed(
            SopmodamMemberPolicy.ANSWER_NOTIFICATION_MIN_GENERATION, generation)
        .mapToObj(userPort::findAllBySoptGeneration)
        .flatMap(List::stream)
        .filter(user -> memberPolicy.isAnswerNotificationTarget(user, generation))
        .map(SopmodamUser::userId)
        .collect(Collectors.toSet());
  }

  private Set<Long> exclude(Set<Long> targetIds, List<Long> excludedIds) {
    Set<Long> excluded = new HashSet<>(excludedIds);
    return targetIds.stream().filter(id -> !excluded.contains(id)).collect(Collectors.toSet());
  }

  private LocalDateTime now() {
    return LocalDateTime.now(clock.withZone(KST));
  }
}
