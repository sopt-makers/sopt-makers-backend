package org.sopt.makers.api.controller.crew.meeting.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.sopt.makers.domain.crew.meeting.MeetingCategory;
import org.sopt.makers.domain.crew.meeting.MeetingJoinablePart;
import org.sopt.makers.domain.crew.meeting.MeetingStatus;
import org.sopt.makers.domain.crew.meeting.service.MeetingService;
import org.sopt.makers.domain.crew.meeting.tag.MeetingKeywordType;

public record GetMeetingsRequest(
    @Min(1) Integer pageNo,
    @Min(1) @Max(100) Integer limit,
    @Size(max = 100) String search,
    List<String> category,
    List<Integer> status,
    List<String> keyword,
    List<MeetingJoinablePart> joinableParts,
    Boolean isOnlyActiveGeneration,
    @Size(max = 100) String query,
    @Min(1) Integer page,
    @Min(1) @Max(100) Integer take) {

  private static final int DEFAULT_PAGE_NO = 1;
  private static final int DEFAULT_LIMIT = 10;

  public int pageNoOrDefault() {
    if (pageNo != null) return pageNo;
    return page == null ? DEFAULT_PAGE_NO : page;
  }

  public int limitOrDefault() {
    if (limit != null) return limit;
    return take == null ? DEFAULT_LIMIT : take;
  }

  public MeetingService.SearchMeetingsCommand toCommand() {
    return new MeetingService.SearchMeetingsCommand(
        search == null ? query : search,
        category == null
            ? List.of()
            : category.stream()
                .filter(v -> !v.isBlank())
                .map(String::trim)
                .map(MeetingCategory::ofValue)
                .distinct()
                .toList(),
        status == null
            ? List.of()
            : status.stream().map(MeetingStatus::ofValue).distinct().toList(),
        keyword == null
            ? List.of()
            : keyword.stream().map(MeetingKeywordType::ofValue).distinct().toList(),
        joinableParts == null ? List.of() : joinableParts,
        Boolean.TRUE.equals(isOnlyActiveGeneration));
  }
}
