package org.sopt.makers.domain.user.port;

import java.util.List;
import java.util.Optional;

public interface PlaygroundSopmodamUserPort {

  Optional<UserInfo> findUserById(Long userId);

  List<UserInfo> findAllByIds(List<Long> userIds);

  List<UserInfo> findAllBySoptGeneration(int generation);

  record UserInfo(Long id, String name, String profileImage, List<ActivityInfo> activities) {}

  record ActivityInfo(int generation, boolean isSopt, String part) {}
}
