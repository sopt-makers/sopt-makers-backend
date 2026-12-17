package org.sopt.makers.domain.crew.meeting.service;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.crew.meeting.*;
import org.sopt.makers.domain.crew.meeting.exception.*;
import org.sopt.makers.domain.crew.meeting.port.*;
import org.sopt.makers.domain.crew.meeting.tag.service.MeetingTagService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CrewMeetingQueryService {
  private final MeetingRepositoryPort meetings;
  private final MemberRepositoryPort members;
  private final MeetingUserPort users;
  private final MeetingApplyRepositoryPort applications;
  private final MeetingTagService tags;
  private final MeetingActiveGenerationPort generations;
  private final Clock clock;

  public MeetingUser profile(Long id) {
    return users
        .findById(id)
        .orElseThrow(() -> new MeetingException(MeetingFailure.NOT_FOUND_USER));
  }

  public List<MeetingUser> directory() {
    return users.findAll();
  }

  public List<Card> recommend(List<Long> ids) {
    var now = LocalDateTime.now(clock);
    return cards(ids == null ? meetings.findRecruiting(now) : meetings.findAllByIds(ids), now);
  }

  public List<Application> applied(Long userId) {
    var mine = applications.findAllByUserIdOrderByIdDesc(userId);
    if (mine.isEmpty()) return List.of();
    var byId =
        cards(
                meetings.findAllByIds(
                    mine.stream().map(MeetingApply::meetingId).distinct().toList()),
                LocalDateTime.now(clock))
            .stream()
            .collect(Collectors.toMap(c -> c.meeting().id(), c -> c));
    return mine.stream()
        .filter(a -> byId.containsKey(a.meetingId()))
        .map(a -> new Application(a, byId.get(a.meetingId())))
        .toList();
  }

  private List<Card> cards(List<Meeting> found, LocalDateTime now) {
    if (found.isEmpty()) return List.of();
    var ids = found.stream().map(Meeting::id).toList();
    var leaders =
        members.findAllByMeetingIdsAndRole(ids, MemberRole.LEADER).stream()
            .collect(Collectors.toMap(Member::meetingId, Member::userId));
    var creators =
        users.findAllById(leaders.values().stream().distinct().toList()).stream()
            .collect(Collectors.toMap(MeetingUser::id, u -> u));
    var counts = new MeetingApplies(applications.findAllByMeetingIds(ids));
    var info = tags.getByMeetingIds(ids);
    int active = generations.getActiveGeneration();
    return found.stream()
        .map(
            m ->
                new Card(
                    m,
                    creators.get(leaders.get(m.id())),
                    counts.getApprovedCount(m.id()),
                    m.getMeetingStatus(now),
                    info.getOrDefault(m.id(), MeetingTagService.MeetingTagInfo.empty()),
                    Objects.equals(m.targetActiveGeneration(), active)
                        && Boolean.TRUE.equals(m.canJoinOnlyActiveGeneration())))
        .toList();
  }

  public record Application(MeetingApply apply, Card card) {}

  public record Card(
      Meeting meeting,
      MeetingUser creator,
      long approvedCount,
      MeetingStatus status,
      MeetingTagService.MeetingTagInfo tags,
      boolean activeOnly) {}
}
