package org.sopt.makers.api.controller.playground.coffeechat;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.sopt.makers.api.controller.playground.coffeechat.dto.CoffeeChatV2Request;
import org.sopt.makers.core.response.BaseResponse;
import org.springframework.http.ResponseEntity;

@Tag(name = "커피챗 V2 API", description = "커피챗 메인·요약 모달·제안 API")
@SecurityRequirement(name = "Authorization")
public interface CoffeeChatV2Api {

  @Operation(
      summary = "최근 후기 목록 조회",
      description =
          """
          최근 등록된 후기를 최대 6개 조회합니다.
          - part 는 작성자의 가장 최근 SOPT 활동 파트입니다. 메이커스 활동은 제외하며, SOPT 활동이 없으면 null 입니다.
          - soptActivities 는 전체 활동이며 최신 기수부터입니다.
          """)
  ResponseEntity<BaseResponse<?>> getRecentReviews();

  @Operation(
      summary = "커피챗 목록 조회",
      description =
          """
          공개 중인 커피챗과 내 커피챗을 조회합니다. 내 커피챗이 맨 앞이고 나머지는 최신 등록순입니다.
          - 보내지 않거나 빈 문자열인 조건은 적용하지 않습니다. section·topicType·career 가 정해진 값이 아니면 400 입니다.
          - isNew 는 최초 오픈부터 30일 이내이고 공개 중일 때만 true 입니다. 수정하거나 다시 공개해도 기간은 초기화되지 않습니다.
          - isBlind 는 내가 숨긴 내 커피챗일 때만 true 입니다.
          """)
  ResponseEntity<BaseResponse<?>> getCoffeeChats(
      @Parameter(hidden = true) Long userId,
      @Parameter(description = "분야: SOPT 활동, 기획, 디자인, 프론트, 백엔드, 앱 개발, 기타") String section,
      @Parameter(description = "주제: 창업, 커리어, 포트폴리오, 이력서/자소서, 면접, 직무 전문성, 자기계발, 네트워킹, 프로젝트, 기타")
          String topicType,
      @Parameter(description = "실무 경험: 인턴 경험, 직장 경험, 창업 중, 프리랜서") String career,
      @Parameter(description = "파트: 기획, 디자인, 안드로이드, iOS, 웹, 서버") String part,
      @Parameter(description = "이름·학교·회사명 검색어") String search);

  @Operation(
      summary = "커피챗 상세 조회 (요약 모달)",
      description =
          """
          요약 모달과 제안 폼에 필요한 정보를 함께 조회합니다. 다른 회원이 숨긴 커피챗은 404 입니다.
          - introduction, guideline 은 입력하지 않았으면 null 이고, 이때 해당 영역을 표시하지 않습니다.
          - topicChipList 는 등록한 주제 중 칩이 있는 주제만 담습니다. 기타는 항상 제외합니다.
          - topicChipList 가 빈 배열이면 칩 영역을 숨기고 메시지를 필수로 받습니다.
          """)
  ResponseEntity<BaseResponse<?>> getCoffeeChatSummary(
      @Parameter(hidden = true) Long userId, Long memberId);

  @Operation(
      summary = "커피챗 제안",
      description =
          """
          커피챗을 연 회원에게 문자로 제안을 보냅니다.
          - 칩을 1개 이상 고르거나 메시지를 입력해야 합니다. 고를 수 있는 칩이 없는 회원에게는 메시지가 필수입니다.
          - 받는 회원이 등록한 주제의 칩이 아니면 400, 커피챗을 등록하지 않았거나 숨긴 회원이면 404 입니다.
          """)
  ResponseEntity<BaseResponse<?>> sendCoffeeChatRequest(
      @Parameter(hidden = true) Long userId, CoffeeChatV2Request request);
}
