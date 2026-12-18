package org.sopt.makers.domain.playground.sopmodam.service;

import java.time.LocalDateTime;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamCardType;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamPhase;

public record SopmodamCurrentCard(
    Long roundId,
    String eventName,
    SopmodamPhase phase,
    SopmodamCardType cardType,
    LocalDateTime voteEndAt,
    LocalDateTime answerEndAt,
    Integer dDay,
    SopmodamQuestion selectedQuestion,
    boolean canVote,
    boolean hasVoted,
    boolean canAnswer,
    boolean hasAnswered,
    Long answerCount) {}
