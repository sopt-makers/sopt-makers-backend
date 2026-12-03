package org.sopt.makers.domain.official.project.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ProjectPlatformType {
  ANDROID("Android"),
  IOS("iOS");

  private final String value;
}
