package org.sopt.makers.api.controller.crew.user;

import static org.sopt.makers.api.controller.crew.meeting.MeetingSuccessCode.*;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.common.resolver.CurrentUserId;
import org.sopt.makers.api.controller.crew.meeting.dto.CrewMeetingCardResponse;
import org.sopt.makers.api.controller.crew.user.dto.CrewUserResponse.*;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.crew.meeting.service.CrewMeetingQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class CrewUserController implements CrewUserApi {
  private final CrewMeetingQueryService queries;

  @Override
  @GetMapping("/user/v2/profile/me")
  public ResponseEntity<BaseResponse<Profile>> profile(@CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(GET_PROFILE, Profile.from(queries.profile(userId)));
  }

  @Override
  @GetMapping("/user/v2")
  public ResponseEntity<BaseResponse<List<DirectoryEntry>>> directory() {
    return ResponseFactory.typedSuccess(
        GET_USERS, queries.directory().stream().map(DirectoryEntry::from).toList());
  }

  @Override
  @GetMapping("/user/v2/apply")
  public ResponseEntity<BaseResponse<Applications>> applied(@CurrentUserId Long userId) {
    return ResponseFactory.typedSuccess(
        GET_APPLICATIONS, Applications.from(queries.applied(userId)));
  }

  @Override
  @GetMapping("/meeting/v2/recommend")
  public ResponseEntity<BaseResponse<Recommendations>> recommend(
      @RequestParam(required = false) List<Long> meetingIds) {
    return ResponseFactory.typedSuccess(
        GET_MEETINGS,
        new Recommendations(
            queries.recommend(meetingIds).stream().map(CrewMeetingCardResponse::from).toList()));
  }
}
