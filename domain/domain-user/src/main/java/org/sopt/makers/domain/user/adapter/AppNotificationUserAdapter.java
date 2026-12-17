package org.sopt.makers.domain.user.adapter;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.core.type.Part;
import org.sopt.makers.domain.user.Activity;
import org.sopt.makers.domain.user.NoticeMemberProfile;
import org.sopt.makers.domain.user.User;
import org.sopt.makers.domain.user.port.AppNotificationUserPort;
import org.sopt.makers.domain.user.service.UserQueryService;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AppNotificationUserAdapter implements AppNotificationUserPort {

  private final UserQueryService userQueryService;

  @Override
  public List<Long> findAllUserIds() {
    return userQueryService.findAllUserIds();
  }

  @Override
  public List<NoticeMemberProfile> findNoticeMemberProfiles(Collection<Long> userIds) {
    return userQueryService.findAllWithActivitiesByIds(List.copyOf(userIds)).stream()
        .map(this::toNoticeMemberProfile)
        .toList();
  }

  private NoticeMemberProfile toNoticeMemberProfile(User user) {
    String latestSoptPart =
        user.activities().activities().stream()
            .filter(Activity::isSopt)
            .max(Comparator.comparingInt(Activity::generation))
            .map(Activity::part)
            .map(Part::getName)
            .orElse(null);
    return new NoticeMemberProfile(
        user.id(), user.profile().name(), user.profile().profileImage(), latestSoptPart);
  }
}
