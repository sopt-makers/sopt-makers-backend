package org.sopt.makers.domain.user.adapter;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.user.User;
import org.sopt.makers.domain.user.port.PlaygroundSopmodamUserPort;
import org.sopt.makers.domain.user.service.UserQueryService;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PlaygroundSopmodamUserAdapter implements PlaygroundSopmodamUserPort {

  private final UserQueryService userQueryService;

  @Override
  public Optional<UserInfo> findUserById(Long userId) {
    return userQueryService.findWithActivitiesById(userId).map(this::toUserInfo);
  }

  @Override
  public List<UserInfo> findAllByIds(List<Long> userIds) {
    return userQueryService.findAllWithActivitiesByIds(userIds).stream()
        .map(this::toUserInfo)
        .toList();
  }

  @Override
  public List<UserInfo> findAllBySoptGeneration(int generation) {
    return findAllByIds(userQueryService.findUserIdsByGenerationAndIsSopt(generation, true));
  }

  private UserInfo toUserInfo(User user) {
    List<ActivityInfo> activities =
        user.activities().activities().stream()
            .map(
                activity ->
                    new ActivityInfo(
                        activity.generation(),
                        activity.isSopt(),
                        activity.part() == null ? null : activity.part().getName()))
            .toList();
    return new UserInfo(
        user.id(), user.profile().name(), user.profile().profileImage(), activities);
  }
}
