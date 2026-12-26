package org.sopt.makers.domain.app.notification.service;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.app.notification.NoticeRecipientStatus;
import org.sopt.makers.domain.app.notification.exception.NotificationException;
import org.sopt.makers.domain.app.notification.exception.NotificationFailure;
import org.sopt.makers.domain.app.notification.port.NotificationRepositoryPort;
import org.sopt.makers.domain.user.NoticeMemberProfile;
import org.sopt.makers.domain.user.port.AppNotificationUserPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OfficialNoticeMemberService {

  private final NotificationRepositoryPort notificationRepositoryPort;
  private final AppNotificationUserPort appNotificationUserPort;

  public Members getMembers(Long userId, Long noticeId) {
    List<NoticeRecipientStatus> recipients =
        notificationRepositoryPort.findOfficialNoticeRecipientStatuses(noticeId);
    if (recipients.isEmpty()) {
      throw new NotificationException(NotificationFailure.NOT_FOUND_NOTIFICATION);
    }

    Map<Long, NoticeMemberProfile> profiles =
        appNotificationUserPort
            .findNoticeMemberProfiles(
                recipients.stream().map(NoticeRecipientStatus::userId).toList())
            .stream()
            .collect(Collectors.toMap(NoticeMemberProfile::userId, Function.identity()));
    Comparator<Member> order = memberOrder(userId);
    Map<Boolean, List<Member>> membersByRead =
        recipients.stream()
            .collect(
                Collectors.partitioningBy(
                    NoticeRecipientStatus::hasRead,
                    Collectors.mapping(
                        recipient ->
                            Member.of(recipient.userId(), profiles.get(recipient.userId())),
                        Collectors.toList())));
    return new Members(
        membersByRead.get(true).stream().sorted(order).toList(),
        membersByRead.get(false).stream().sorted(order).toList());
  }

  public long getReadCount(Long noticeId) {
    return notificationRepositoryPort.countOfficialNoticeReadMembers(noticeId);
  }

  private Comparator<Member> memberOrder(Long userId) {
    return Comparator.<Member, Boolean>comparing(member -> !Objects.equals(member.userId(), userId))
        .thenComparing(member -> !startsWithHangul(member.name()))
        .thenComparing(Member::name, Comparator.nullsLast(Collator.getInstance(Locale.KOREAN)))
        .thenComparing(Member::userId);
  }

  private boolean startsWithHangul(String name) {
    return name != null
        && !name.isBlank()
        && Character.UnicodeScript.of(name.stripLeading().codePointAt(0))
            == Character.UnicodeScript.HANGUL;
  }

  public record Members(List<Member> readMembers, List<Member> unreadMembers) {}

  public record Member(Long userId, String name, String profileImage, String part) {

    private static Member of(Long userId, NoticeMemberProfile profile) {
      if (profile == null) {
        return new Member(userId, null, null, null);
      }
      return new Member(userId, profile.name(), profile.profileImage(), profile.part());
    }
  }
}
