package org.sopt.makers.api.controller.crew.meeting.dto;

import java.time.LocalDateTime;
import java.util.List;
import org.sopt.makers.domain.crew.meeting.*;
import org.sopt.makers.domain.crew.meeting.service.CrewMeetingQueryService;

public record CrewMeetingCardResponse(
    Long id,
    String title,
    String subTitle,
    Integer targetActiveGeneration,
    List<MeetingJoinablePart> joinableParts,
    String category,
    boolean canJoinOnlyActiveGeneration,
    int status,
    List<MeetingImage> imageURL,
    Boolean isMentorNeeded,
    MeetingJoinInfo joinInfo,
    LocalDateTime startDate,
    LocalDateTime endDate,
    LocalDateTime mStartDate,
    LocalDateTime mEndDate,
    Integer capacity,
    MeetingUserProfileResponse user,
    long approvedCount,
    List<String> welcomeMessageTypes,
    List<String> meetingKeywordTypes,
    boolean isCoLeader) {
  public static CrewMeetingCardResponse from(CrewMeetingQueryService.Card card) {
    var m = card.meeting();
    return new CrewMeetingCardResponse(
        m.id(),
        m.title(),
        m.subTitle(),
        m.targetActiveGeneration(),
        m.joinableParts(),
        m.category().getValue(),
        card.activeOnly(),
        card.status().getValue(),
        m.images(),
        m.isMentorNeeded(),
        m.joinInfo(),
        m.startDate(),
        m.endDate(),
        m.activityStartDate(),
        m.activityEndDate(),
        m.capacity(),
        MeetingUserProfileResponse.from(card.creator()),
        card.approvedCount(),
        MeetingTagMapper.fromWelcomeMessageTypes(card.tags().welcomeMessageTypes()),
        MeetingTagMapper.fromMeetingKeywordTypes(card.tags().meetingKeywordTypes()),
        false);
  }
}
