package org.sopt.makers.api.controller.admin.officialnotice;

import static org.sopt.makers.api.controller.admin.officialnotice.AdminOfficialNoticeSuccessCode.SUCCESS_CREATE_NOTICE_IMAGE_UPLOAD_URL;
import static org.sopt.makers.api.controller.admin.officialnotice.AdminOfficialNoticeSuccessCode.SUCCESS_DELETE_NOTICE;
import static org.sopt.makers.api.controller.admin.officialnotice.AdminOfficialNoticeSuccessCode.SUCCESS_GET_NOTICE;
import static org.sopt.makers.api.controller.admin.officialnotice.AdminOfficialNoticeSuccessCode.SUCCESS_GET_NOTICES;
import static org.sopt.makers.api.controller.admin.officialnotice.AdminOfficialNoticeSuccessCode.SUCCESS_SCHEDULE_NOTICE;
import static org.sopt.makers.api.controller.admin.officialnotice.AdminOfficialNoticeSuccessCode.SUCCESS_SEND_NOTICE;
import static org.sopt.makers.api.controller.admin.officialnotice.AdminOfficialNoticeSuccessCode.SUCCESS_UPDATE_NOTICE;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.controller.admin.officialnotice.dto.AdminOfficialNoticeRequest;
import org.sopt.makers.api.controller.admin.officialnotice.dto.AdminOfficialNoticeResponse;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeImageService;
import org.sopt.makers.domain.admin.officialnotice.service.OfficialNoticeService;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 레거시 operation의 공지 API와 같은 경로다. 전환 때 어드민 웹이 그대로 호출한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/notices")
public class AdminOfficialNoticeController implements AdminOfficialNoticeApi {

  private final OfficialNoticeService noticeService;
  private final OfficialNoticeImageService noticeImageService;

  @Override
  @PostMapping("/images/presigned-url")
  public ResponseEntity<BaseResponse<?>> createImageUploadUrls(
      @Valid @RequestBody AdminOfficialNoticeRequest.ImageUploadUrlRequest request) {
    return ResponseFactory.success(
        SUCCESS_CREATE_NOTICE_IMAGE_UPLOAD_URL,
        AdminOfficialNoticeResponse.ImageUploadUrls.from(
            noticeImageService.createUploadUrls(request.contentTypes())));
  }

  @Override
  @PostMapping
  public ResponseEntity<BaseResponse<?>> createNotice(
      @Valid @RequestBody AdminOfficialNoticeRequest.CreateRequest request) {
    long noticeId = noticeService.createNotice(request.toCommand());
    return ResponseFactory.success(
        request.isReserved() ? SUCCESS_SCHEDULE_NOTICE : SUCCESS_SEND_NOTICE,
        new AdminOfficialNoticeResponse.NoticeCreated(noticeId));
  }

  @Override
  @GetMapping
  public ResponseEntity<BaseResponse<?>> getNotices(
      @RequestParam(required = false) Integer generation,
      @RequestParam(required = false) AlarmStatus status,
      Pageable pageable) {
    return ResponseFactory.success(
        SUCCESS_GET_NOTICES,
        AdminOfficialNoticeResponse.NoticeList.from(
            noticeService.getNotices(
                generation, status, pageable.getPageNumber(), pageable.getPageSize())));
  }

  @Override
  @GetMapping("/{noticeId}")
  public ResponseEntity<BaseResponse<?>> getNotice(@PathVariable long noticeId) {
    return ResponseFactory.success(
        SUCCESS_GET_NOTICE,
        AdminOfficialNoticeResponse.NoticeDetail.from(noticeService.getNotice(noticeId)));
  }

  @Override
  @PutMapping("/{noticeId}")
  public ResponseEntity<BaseResponse<?>> updateNotice(
      @PathVariable long noticeId,
      @Valid @RequestBody AdminOfficialNoticeRequest.UpdateRequest request) {
    noticeService.updateNotice(noticeId, request.toCommand());
    return ResponseFactory.success(SUCCESS_UPDATE_NOTICE);
  }

  @Override
  @DeleteMapping("/{noticeId}")
  public ResponseEntity<BaseResponse<?>> deleteNotice(@PathVariable long noticeId) {
    noticeService.deleteNotice(noticeId);
    return ResponseFactory.success(SUCCESS_DELETE_NOTICE);
  }
}
