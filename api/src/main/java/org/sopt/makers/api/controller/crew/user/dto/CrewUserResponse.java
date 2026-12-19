package org.sopt.makers.api.controller.crew.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.*;
import org.sopt.makers.api.controller.crew.meeting.dto.CrewMeetingCardResponse;
import org.sopt.makers.domain.crew.meeting.MeetingUser;
import org.sopt.makers.domain.crew.meeting.service.CrewMeetingQueryService;

public final class CrewUserResponse {
  private CrewUserResponse() {}

  @Schema(
      name = "CrewProfile",
      requiredProperties = {"id", "orgId", "name", "hasActivities", "generations"})
  public record Profile(
      Long id,
      Long orgId,
      String name,
      String profileImage,
      boolean hasActivities,
      List<Integer> generations) {
    public static Profile from(MeetingUser u) {
      return new Profile(
          u.id(),
          u.id(),
          u.name(),
          u.profileImage(),
          !u.activities().isEmpty(),
          u.activities().stream()
              .map(a -> a.generation())
              .distinct()
              .sorted(Comparator.reverseOrder())
              .toList());
    }
  }

  public record DirectoryEntry(
      Long userId,
      Long orgId,
      String userName,
      String recentPart,
      Integer recentGeneration,
      String profileImageUrl) {
    public static DirectoryEntry from(MeetingUser u) {
      var a = u.findLatestActivity();
      return new DirectoryEntry(
          u.id(),
          u.id(),
          u.name(),
          a.map(v -> v.part()).map(p -> p.getName()).orElse(null),
          a.map(v -> v.generation()).orElse(null),
          u.profileImage());
    }
  }

  public record Applications(List<AppliedMeeting> apply, int count) {
    public static Applications from(List<CrewMeetingQueryService.Application> rows) {
      return new Applications(
          rows.stream()
              .map(
                  r ->
                      new AppliedMeeting(
                          r.apply().id(),
                          r.apply().status().getValue(),
                          CrewMeetingCardResponse.from(r.card())))
              .toList(),
          rows.size());
    }
  }

  public record AppliedMeeting(Long id, int status, CrewMeetingCardResponse meeting) {}

  public record Recommendations(List<CrewMeetingCardResponse> meetings) {}
}
