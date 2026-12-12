package org.sopt.makers.domain.playground.sopmodam;

import java.util.List;

// lastGeneration: 마지막 SOPT 활동 기수. SOPT 활동이 없으면 null
public record SopmodamUser(Long userId, Integer lastGeneration, List<Activity> activities) {

  public record Activity(int generation, boolean isSopt) {}
}
