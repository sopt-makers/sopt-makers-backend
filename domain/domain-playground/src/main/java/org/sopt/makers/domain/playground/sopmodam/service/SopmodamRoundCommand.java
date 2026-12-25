package org.sopt.makers.domain.playground.sopmodam.service;

import java.time.LocalDateTime;

public record SopmodamRoundCommand(
    Integer generation,
    String eventName,
    LocalDateTime voteStartAt,
    LocalDateTime voteEndAt,
    LocalDateTime answerEndAt,
    LocalDateTime revealEndAt) {}
