package org.sopt.makers.domain.playground.coffeechat.enums;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum WorkExperience {
  INTERN("인턴 경험", Set.of(Career.INTERN)),
  WORK("직장 경험", Set.of(Career.WORK, Career.JUNIOR, Career.MIDDLE, Career.SENIOR)),
  STARTUP("창업 중", Set.of(Career.STARTUP)),
  FREELANCER("프리랜서", Set.of(Career.FREELANCER));

  private final String title;
  private final Set<Career> careers;

  public static WorkExperience fromTitle(String title) {
    return Arrays.stream(values())
        .filter(experience -> experience.title.equals(title))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Unknown WorkExperience title: " + title));
  }

  public static Optional<WorkExperience> from(Career career) {
    return Arrays.stream(values()).filter(experience -> experience.includes(career)).findFirst();
  }

  public boolean includes(Career career) {
    return careers.contains(career);
  }
}
