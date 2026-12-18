package org.sopt.makers.api.controller.playground.sopmodam;

import static lombok.AccessLevel.PRIVATE;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.core.code.SuccessCode;

@Getter
@RequiredArgsConstructor(access = PRIVATE)
public enum SopmodamSuccessCode implements SuccessCode {
  GET_CURRENT_CARD(200, "솝모담 홈 카드 조회에 성공했습니다."),
  GET_QUESTIONS(200, "솝모담 투표 화면 조회에 성공했습니다."),
  GET_ANSWERS(200, "솝모담 답변 목록 조회에 성공했습니다."),
  GET_MY_ANSWER(200, "솝모담 내 답변 조회에 성공했습니다."),
  CREATE_ANSWER(201, "솝모담 답변 작성에 성공했습니다."),
  UPDATE_ANSWER(200, "솝모담 답변 수정에 성공했습니다."),
  VOTE(201, "솝모담 질문 투표에 성공했습니다."),
  CREATE_ROUND(201, "솝모담 회차 생성에 성공했습니다."),
  GET_ROUNDS(200, "솝모담 회차 목록 조회에 성공했습니다."),
  GET_ROUND(200, "솝모담 회차 상세 조회에 성공했습니다."),
  UPDATE_ROUND(200, "솝모담 회차 수정에 성공했습니다."),
  SELECT_QUESTION(200, "솝모담 최종 질문 지정에 성공했습니다."),
  ADD_QUESTION(201, "솝모담 질문 추가에 성공했습니다."),
  UPDATE_QUESTION(200, "솝모담 질문 수정에 성공했습니다."),
  DELETE_QUESTION(200, "솝모담 질문 삭제에 성공했습니다.");

  private final int statusCode;
  private final String message;
}
