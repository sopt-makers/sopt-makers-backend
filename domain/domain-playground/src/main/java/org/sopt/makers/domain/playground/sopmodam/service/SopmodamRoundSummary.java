package org.sopt.makers.domain.playground.sopmodam.service;

import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.domain.playground.sopmodam.enums.SopmodamPhase;

public record SopmodamRoundSummary(SopmodamRound round, SopmodamPhase phase) {}
