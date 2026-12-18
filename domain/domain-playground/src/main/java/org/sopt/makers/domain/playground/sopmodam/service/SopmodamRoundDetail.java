package org.sopt.makers.domain.playground.sopmodam.service;

import java.util.List;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamPhase;

public record SopmodamRoundDetail(
    SopmodamRound round,
    SopmodamPhase phase,
    int totalVoteCount,
    long answerCount,
    boolean needsSelection,
    List<SopmodamQuestion> questions) {}
