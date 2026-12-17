package org.sopt.makers.api.controller.crew.meeting;

import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.common.resolver.CurrentUserId;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.crew.meeting.service.MeetingFileService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/meeting/v2")
@RequiredArgsConstructor
public class MeetingFileController implements MeetingFileApi {
  private final MeetingFileService files;

  @Override
  @GetMapping("/{meetingId}/list/csv")
  public ResponseEntity<BaseResponse<ApplicantsCsv>> csv(
      @PathVariable Long meetingId,
      @RequestParam(defaultValue = "asc") String order,
      @CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        MeetingSuccessCode.GET_CSV, new ApplicantsCsv(files.csv(meetingId, userId, order)));
  }

  @Override
  @GetMapping("/presigned-url")
  public ResponseEntity<BaseResponse<CrewUploadForm>> upload(@RequestParam String contentType) {
    var form = files.uploadForm(contentType);
    return ResponseFactory.typedSuccess(
        MeetingSuccessCode.GET_UPLOAD, new CrewUploadForm(form.url(), form.fields()));
  }
}
