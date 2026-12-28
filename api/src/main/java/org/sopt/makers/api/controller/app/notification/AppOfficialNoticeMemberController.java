package org.sopt.makers.api.controller.app.notification;

import static org.sopt.makers.api.controller.app.notification.AppNotificationSuccessCode.GET_OFFICIAL_NOTICE_MEMBERS;
import static org.sopt.makers.api.controller.app.notification.AppNotificationSuccessCode.GET_OFFICIAL_NOTICE_READ_COUNT;

import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.common.resolver.CurrentUserId;
import org.sopt.makers.api.controller.app.notification.dto.OfficialNoticeMembersResponse;
import org.sopt.makers.api.controller.app.notification.dto.OfficialNoticeReadCountResponse;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.app.notification.service.OfficialNoticeMemberService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v2/official-notices")
@RequiredArgsConstructor
public class AppOfficialNoticeMemberController implements AppOfficialNoticeMemberApi {

  private final OfficialNoticeMemberService officialNoticeMemberService;

  @Override
  @GetMapping("/{noticeId}/members")
  public ResponseEntity<BaseResponse<OfficialNoticeMembersResponse>> getMembers(
      @CurrentUserId Long userId, @PathVariable Long noticeId) {
    return ResponseFactory.typedSuccess(
        GET_OFFICIAL_NOTICE_MEMBERS,
        OfficialNoticeMembersResponse.from(
            officialNoticeMemberService.getMembers(userId, noticeId)));
  }

  @Override
  @GetMapping("/{noticeId}/read-count")
  public ResponseEntity<BaseResponse<OfficialNoticeReadCountResponse>> getReadCount(
      @PathVariable Long noticeId) {
    return ResponseFactory.typedSuccess(
        GET_OFFICIAL_NOTICE_READ_COUNT,
        new OfficialNoticeReadCountResponse(officialNoticeMemberService.getReadCount(noticeId)));
  }
}
