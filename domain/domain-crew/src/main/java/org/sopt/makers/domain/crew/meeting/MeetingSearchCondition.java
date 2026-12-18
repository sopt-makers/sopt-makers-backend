package org.sopt.makers.domain.crew.meeting;

import java.time.LocalDateTime;
import java.util.List;
import org.sopt.makers.domain.crew.meeting.tag.MeetingKeywordType;

public record MeetingSearchCondition(
    String search,
    List<MeetingCategory> categories,
    List<MeetingStatus> statuses,
    List<MeetingKeywordType> keywords,
    List<MeetingJoinablePart> joinableParts,
    Integer activeGeneration,
    LocalDateTime now) {

  public MeetingSearchCondition {
    search = search == null || search.isBlank() ? null : search.trim();
  }
}
