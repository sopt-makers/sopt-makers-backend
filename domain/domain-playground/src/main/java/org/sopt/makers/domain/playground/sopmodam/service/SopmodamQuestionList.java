package org.sopt.makers.domain.playground.sopmodam.service;

import java.time.LocalDateTime;
import java.util.List;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;

public record SopmodamQuestionList(
    Long roundId,
    String eventName,
    LocalDateTime voteEndAt,
    Integer dDay,
    boolean canVote,
    boolean hasVoted,
    Long myVoteQuestionId,
    List<SopmodamQuestion> questions) {}
