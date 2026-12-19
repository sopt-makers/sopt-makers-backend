package org.sopt.makers.api.controller.crew.dining;

import static lombok.AccessLevel.PRIVATE;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.core.code.SuccessCode;

@Getter
@RequiredArgsConstructor(access = PRIVATE)
public enum DiningSuccessCode implements SuccessCode {
  OK(200, "회식 요청을 처리했습니다."),
  CREATED(201, "회식 등록 요청을 처리했습니다.");

  private final int statusCode;
  private final String message;
}
