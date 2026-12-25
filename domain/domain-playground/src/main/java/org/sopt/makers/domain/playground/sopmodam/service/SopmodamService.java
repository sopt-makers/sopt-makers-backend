package org.sopt.makers.domain.playground.sopmodam.service;

import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.ALREADY_ANSWERED;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.ALREADY_VOTED;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.ANSWER_BLANK;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.ANSWER_TOO_LONG;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.FINAL_QUESTION_NOT_DECIDED;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.NOT_ANSWER_OWNER;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.NOT_FOUND_ANSWER;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.NOT_REVEALED;
import static org.sopt.makers.domain.playground.sopmodam.exception.SopmodamFailure.NOT_VOTING_PERIOD;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.playground.sopmodam.SopmodamAnswer;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestionVote;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamCardType;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamMemberType;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamPhase;
import org.sopt.makers.domain.playground.sopmodam.exception.SopmodamException;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamAnswerRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamQuestionRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamRoundRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamVoteRepositoryPort;
import org.sopt.makers.domain.playground.sopmodam.util.DdayUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SopmodamService {

  private static final ZoneId KST = ZoneId.of("Asia/Seoul");
  private static final int MAX_ANSWER_LENGTH = 500;

  private final SopmodamRoundRepositoryPort roundRepositoryPort;
  private final SopmodamQuestionRepositoryPort questionRepositoryPort;
  private final SopmodamVoteRepositoryPort voteRepositoryPort;
  private final SopmodamAnswerRepositoryPort answerRepositoryPort;
  private final SopmodamReader reader;
  private final SopmodamFinalQuestionSelector finalQuestionSelector;
  private final SopmodamMemberPolicy memberPolicy;
  private final SopmodamRoundPolicy roundPolicy;
  private final Clock clock;

  @Transactional
  public Optional<SopmodamCurrentCard> getCurrentCard(Long userId) {
    LocalDateTime now = now();
    Optional<SopmodamRound> currentRound = roundRepositoryPort.findCurrent(now);
    if (currentRound.isEmpty()) {
      return Optional.empty();
    }
    SopmodamRound round = currentRound.get();
    if (round.isRevealEnded(now)) {
      return Optional.empty();
    }
    SopmodamPhase phase = round.phaseAt(now);

    Optional<SopmodamCardType> cardType =
        SopmodamCardType.of(phase, resolveMemberType(userId, round));
    if (cardType.isEmpty()) {
      return Optional.empty();
    }
    if (cardType.get() == SopmodamCardType.VOTE) {
      return Optional.of(toVoteCard(round, phase, userId, now));
    }

    SopmodamRound selectedRound = finalQuestionSelector.selectIfAbsent(round, now);
    return reader
        .findFinalQuestion(selectedRound)
        .map(
            finalQuestion ->
                toAnswerCard(selectedRound, phase, cardType.get(), finalQuestion, userId, now));
  }

  @Transactional(readOnly = true)
  public SopmodamQuestionList getQuestions(Long userId, Long roundId) {
    LocalDateTime now = now();
    SopmodamRound round = reader.getRound(roundId);
    memberPolicy.validateCanVote(resolveMemberType(userId, round));

    SopmodamPhase phase = round.phaseAt(now);
    if (phase == SopmodamPhase.SCHEDULED) {
      throw new SopmodamException(NOT_VOTING_PERIOD);
    }

    List<SopmodamQuestion> questions = questionRepositoryPort.findAllByRoundId(roundId);
    Long myVoteQuestionId = voteRepositoryPort.findVotedQuestionId(roundId, userId).orElse(null);
    boolean isVoting = phase == SopmodamPhase.VOTING;
    boolean hasVoted = myVoteQuestionId != null;

    return new SopmodamQuestionList(
        round.id(),
        round.eventName(),
        round.voteEndAt(),
        isVoting ? DdayUtil.calculateDDay(round.voteEndAt(), now) : null,
        isVoting && !hasVoted,
        hasVoted,
        myVoteQuestionId,
        questions);
  }

  @Transactional
  public Optional<SopmodamAnswerList> getAnswers(Long roundId) {
    LocalDateTime now = now();
    SopmodamRound round = reader.getRound(roundId);
    if (round.phaseAt(now) != SopmodamPhase.REVEALED) {
      throw new SopmodamException(NOT_REVEALED);
    }
    if (round.isRevealEnded(now)) {
      return Optional.empty();
    }
    return Optional.of(reader.getAnswerList(finalQuestionSelector.selectIfAbsent(round, now)));
  }

  @Transactional
  public void vote(Long userId, Long roundId, Long questionId) {
    LocalDateTime now = now();
    SopmodamRound round = reader.getRound(roundId);
    memberPolicy.validateCanVote(resolveMemberType(userId, round));
    if (round.phaseAt(now) != SopmodamPhase.VOTING) {
      throw new SopmodamException(NOT_VOTING_PERIOD);
    }

    SopmodamQuestion question = reader.getQuestionInRound(questionId, roundId);
    if (voteRepositoryPort.existsByRoundIdAndMemberId(roundId, userId)) {
      throw new SopmodamException(ALREADY_VOTED);
    }
    voteRepositoryPort.save(SopmodamQuestionVote.create(roundId, question.id(), userId));
    questionRepositoryPort.increaseVoteCount(question.id());
  }

  @Transactional
  public SopmodamMyAnswer getMyAnswer(Long userId, Long roundId) {
    LocalDateTime now = now();
    SopmodamRound round = reader.getRound(roundId);
    memberPolicy.validateCanAnswer(resolveMemberType(userId, round));

    SopmodamPhase phase = round.phaseAt(now);
    if (!phase.isVoteEnded()) {
      throw new SopmodamException(FINAL_QUESTION_NOT_DECIDED);
    }
    round = finalQuestionSelector.selectIfAbsent(round, now);
    SopmodamQuestion finalQuestion =
        reader
            .findFinalQuestion(round)
            .orElseThrow(() -> new SopmodamException(FINAL_QUESTION_NOT_DECIDED));
    SopmodamAnswer answer =
        answerRepositoryPort.findByRoundIdAndMemberId(roundId, userId).orElse(null);

    return new SopmodamMyAnswer(
        round.id(), finalQuestion, round.answerEndAt(), phase == SopmodamPhase.ANSWERING, answer);
  }

  @Transactional
  public SopmodamAnswer createAnswer(Long userId, Long roundId, String content) {
    validateAnswerContent(content);
    LocalDateTime now = now();
    SopmodamRound round = reader.getRoundForUpdate(roundId);
    memberPolicy.validateCanAnswer(resolveMemberType(userId, round));
    roundPolicy.validateAnsweringPhase(round, now);

    round = finalQuestionSelector.selectIfAbsent(round, now);
    SopmodamQuestion selectedQuestion = reader.getSelectedQuestion(round);
    if (answerRepositoryPort.existsByQuestionIdAndMemberId(selectedQuestion.id(), userId)) {
      throw new SopmodamException(ALREADY_ANSWERED);
    }
    return answerRepositoryPort.save(SopmodamAnswer.create(selectedQuestion.id(), userId, content));
  }

  @Transactional
  public SopmodamAnswer updateAnswer(Long userId, Long answerId, String content) {
    validateAnswerContent(content);
    LocalDateTime now = now();
    SopmodamAnswer answer =
        answerRepositoryPort
            .findById(answerId)
            .orElseThrow(() -> new SopmodamException(NOT_FOUND_ANSWER));
    if (!answer.isWrittenBy(userId)) {
      throw new SopmodamException(NOT_ANSWER_OWNER);
    }

    SopmodamQuestion question = reader.getQuestion(answer.questionId());
    roundPolicy.validateAnsweringPhase(reader.getRound(question.roundId()), now);
    return answerRepositoryPort.updateContent(answerId, content);
  }

  private void validateAnswerContent(String content) {
    if (content == null || content.length() > MAX_ANSWER_LENGTH) {
      throw new SopmodamException(ANSWER_TOO_LONG);
    }
    if (content.isBlank()) {
      throw new SopmodamException(ANSWER_BLANK);
    }
  }

  private SopmodamMemberType resolveMemberType(Long userId, SopmodamRound round) {
    return memberPolicy.resolveType(reader.getUser(userId), round.generation());
  }

  private SopmodamCurrentCard toVoteCard(
      SopmodamRound round, SopmodamPhase phase, Long userId, LocalDateTime now) {
    boolean hasVoted = voteRepositoryPort.existsByRoundIdAndMemberId(round.id(), userId);
    boolean hasAnswered = answerRepositoryPort.existsByRoundIdAndMemberId(round.id(), userId);

    return new SopmodamCurrentCard(
        round.id(),
        round.eventName(),
        phase,
        SopmodamCardType.VOTE,
        round.voteEndAt(),
        round.answerEndAt(),
        DdayUtil.calculateDDay(round.voteEndAt(), now),
        null,
        !hasVoted,
        hasVoted,
        false,
        hasAnswered,
        null);
  }

  private SopmodamCurrentCard toAnswerCard(
      SopmodamRound round,
      SopmodamPhase phase,
      SopmodamCardType cardType,
      SopmodamQuestion finalQuestion,
      Long userId,
      LocalDateTime now) {
    boolean isRevealed = cardType == SopmodamCardType.REVEALED;
    boolean hasVoted = voteRepositoryPort.existsByRoundIdAndMemberId(round.id(), userId);
    boolean hasAnswered = answerRepositoryPort.existsByRoundIdAndMemberId(round.id(), userId);

    return new SopmodamCurrentCard(
        round.id(),
        round.eventName(),
        phase,
        cardType,
        round.voteEndAt(),
        round.answerEndAt(),
        isRevealed ? null : DdayUtil.calculateDDay(round.answerEndAt(), now),
        finalQuestion,
        false,
        hasVoted,
        cardType == SopmodamCardType.ANSWER_COLLECTING,
        hasAnswered,
        isRevealed ? answerRepositoryPort.countByRoundId(round.id()) : null);
  }

  private LocalDateTime now() {
    return LocalDateTime.now(clock.withZone(KST));
  }
}
