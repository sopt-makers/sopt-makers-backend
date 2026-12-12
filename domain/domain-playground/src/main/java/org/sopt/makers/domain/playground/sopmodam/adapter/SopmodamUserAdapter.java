package org.sopt.makers.domain.playground.sopmodam.adapter;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.playground.sopmodam.SopmodamUser;
import org.sopt.makers.domain.playground.sopmodam.SopmodamWriter;
import org.sopt.makers.domain.playground.sopmodam.port.SopmodamUserPort;
import org.sopt.makers.domain.user.port.PlaygroundSopmodamUserPort;
import org.sopt.makers.domain.user.port.PlaygroundSopmodamUserPort.ActivityInfo;
import org.sopt.makers.domain.user.port.PlaygroundSopmodamUserPort.UserInfo;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SopmodamUserAdapter implements SopmodamUserPort {

  private static final int MAKERS_GENERATION_OFFSET = 30;
  private static final int LAST_OFFSET_MAKERS_GENERATION = 4;

  private final PlaygroundSopmodamUserPort playgroundSopmodamUserPort;

  @Override
  public Optional<SopmodamUser> findUser(Long userId) {
    return playgroundSopmodamUserPort.findUserById(userId).map(this::toUser);
  }

  @Override
  public List<SopmodamUser> findAllBySoptGeneration(int generation) {
    return playgroundSopmodamUserPort.findAllBySoptGeneration(generation).stream()
        .map(this::toUser)
        .toList();
  }

  @Override
  public Map<Long, SopmodamWriter> getWriters(List<Long> userIds) {
    if (userIds.isEmpty()) {
      return Map.of();
    }
    return playgroundSopmodamUserPort.findAllByIds(userIds).stream()
        .map(this::toWriter)
        .collect(Collectors.toMap(SopmodamWriter::memberId, Function.identity()));
  }

  private SopmodamUser toUser(UserInfo user) {
    List<SopmodamUser.Activity> activities =
        user.activities().stream()
            .map(activity -> new SopmodamUser.Activity(activity.generation(), activity.isSopt()))
            .toList();
    return new SopmodamUser(user.id(), findLastSoptGeneration(user), activities);
  }

  private SopmodamWriter toWriter(UserInfo user) {
    Optional<ActivityInfo> latest =
        user.activities().stream().max(Comparator.comparingInt(this::normalizedGeneration));
    return new SopmodamWriter(
        user.id(),
        user.name(),
        user.profileImage(),
        latest.map(ActivityInfo::generation).orElse(findLastSoptGeneration(user)),
        latest.map(ActivityInfo::part).orElse(null));
  }

  private Integer findLastSoptGeneration(UserInfo user) {
    return user.activities().stream()
        .filter(ActivityInfo::isSopt)
        .map(ActivityInfo::generation)
        .max(Integer::compare)
        .orElse(null);
  }

  // 메이커스 1~4기는 SOPT 31~34기와 같은 시기라 SOPT 기수로 맞춰 최근 활동을 고른다
  private int normalizedGeneration(ActivityInfo activity) {
    if (!activity.isSopt() && activity.generation() <= LAST_OFFSET_MAKERS_GENERATION) {
      return activity.generation() + MAKERS_GENERATION_OFFSET;
    }
    return activity.generation();
  }
}
