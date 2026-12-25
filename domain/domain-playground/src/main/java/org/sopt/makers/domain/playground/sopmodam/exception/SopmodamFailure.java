package org.sopt.makers.domain.playground.sopmodam.exception;

import static lombok.AccessLevel.PRIVATE;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.core.code.FailureCode;

@Getter
@RequiredArgsConstructor(access = PRIVATE)
public enum SopmodamFailure implements FailureCode {
  NOT_VOTING_PERIOD(400, "투표 기간이 아닙니다."),
  NOT_ANSWERING_PERIOD(400, "답변 모집 기간이 아닙니다."),
  NOT_REVEALED(400, "아직 공개되지 않은 답변입니다."),
  FINAL_QUESTION_NOT_DECIDED(400, "최종 질문이 아직 선정되지 않았습니다."),
  FINAL_QUESTION_NOT_SELECTED(400, "최종 질문이 선정되지 않았습니다."),
  ANSWER_TOO_LONG(400, "답변 글자수가 초과되었습니다."),
  ANSWER_BLANK(400, "답변 내용을 입력해주세요."),
  INVALID_SCHEDULE_ORDER(400, "일정은 투표 시작 < 투표 마감 < 답변 마감 순서여야 합니다."),
  INVALID_REVEAL_END_AT(400, "답변 공개 마감은 답변 마감보다 늦어야 합니다."),
  VOTE_START_AT_LOCKED(400, "투표가 시작된 회차는 투표 시작 시각을 변경할 수 없습니다."),
  VOTE_END_AT_LOCKED(400, "투표가 종료된 회차는 투표 마감 시각을 변경할 수 없습니다."),
  QUESTION_NOT_EDITABLE(400, "투표가 시작된 회차의 질문은 변경할 수 없습니다."),
  VOTE_NOT_ENDED(400, "투표가 아직 끝나지 않았습니다."),
  ALREADY_REVEALED(400, "이미 답변 공개 단계입니다."),
  NOT_VOTED_TARGET_OUT_OF_PERIOD(400, "투표 미참여 대상은 투표 기간에만 추출할 수 있습니다."),
  NOT_ANSWERED_TARGET_OUT_OF_PERIOD(400, "경험담 미작성 대상은 답변 모집 기간에만 추출할 수 있습니다."),

  VOTE_NOT_ALLOWED(403, "질문 투표는 활동 기수만 참여할 수 있습니다."),
  ANSWER_NOT_ALLOWED(403, "답변 권한이 없습니다."),
  NOT_ANSWER_OWNER(403, "본인의 답변이 아닙니다."),

  NOT_FOUND_ROUND(404, "존재하지 않는 솝모담 회차입니다."),
  NOT_FOUND_QUESTION(404, "존재하지 않는 질문입니다."),
  NOT_FOUND_QUESTION_IN_ROUND(404, "해당 회차에 존재하지 않는 질문입니다."),
  NOT_FOUND_ANSWER(404, "존재하지 않는 답변입니다."),
  NOT_FOUND_USER(404, "존재하지 않는 사용자입니다."),

  ALREADY_VOTED(409, "이미 투표한 회차입니다."),
  ALREADY_ANSWERED(409, "이미 답변하셨습니다."),
  OVERLAPPING_ROUND(409, "다른 회차와 일정이 겹칩니다."),
  ANSWER_EXISTS(409, "이미 답변이 존재하는 회차입니다.");

  private final int statusCode;
  private final String message;
}
