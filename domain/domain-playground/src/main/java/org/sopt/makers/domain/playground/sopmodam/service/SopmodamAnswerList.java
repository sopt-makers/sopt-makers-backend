package org.sopt.makers.domain.playground.sopmodam.service;

import java.util.List;
import org.sopt.makers.domain.playground.sopmodam.SopmodamAnswer;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.domain.playground.sopmodam.SopmodamWriter;

public record SopmodamAnswerList(
    Long roundId, String eventName, SopmodamQuestion question, List<Item> answers) {

  public record Item(SopmodamAnswer answer, SopmodamWriter writer) {}
}
