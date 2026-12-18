package org.sopt.makers.domain.playground.sopmodam.service;

import java.time.LocalDateTime;
import org.sopt.makers.domain.playground.sopmodam.SopmodamAnswer;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;

public record SopmodamMyAnswer(
    Long roundId,
    SopmodamQuestion question,
    LocalDateTime answerEndAt,
    boolean canEdit,
    SopmodamAnswer answer) {}
