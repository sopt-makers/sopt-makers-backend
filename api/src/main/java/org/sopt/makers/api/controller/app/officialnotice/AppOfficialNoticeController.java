package org.sopt.makers.api.controller.app.officialnotice;

import static org.sopt.makers.api.controller.app.officialnotice.AppOfficialNoticeSuccessCode.SUCCESS_GET_NOTICE;

import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.common.resolver.CurrentUserId;
import org.sopt.makers.api.controller.app.officialnotice.dto.AppOfficialNoticeResponse;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.admin.officialnotice.service.AppOfficialNoticeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 레거시 operation의 앱 공지 상세와 같은 경로다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/app/notices")
public class AppOfficialNoticeController implements AppOfficialNoticeApi {

  private final AppOfficialNoticeService appOfficialNoticeService;

  @Override
  @GetMapping("/{noticeId}")
  public ResponseEntity<BaseResponse<AppOfficialNoticeResponse>> getNotice(
      @CurrentUserId Long userId, @PathVariable long noticeId) {
    return ResponseFactory.typedSuccess(
        SUCCESS_GET_NOTICE,
        AppOfficialNoticeResponse.from(
            appOfficialNoticeService.getReceivedNotice(userId, noticeId)));
  }
}
