package org.sopt.makers.domain.admin.alarm;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AlarmCategory {
  NOTICE("공지"),
  NEWS("소식"),
  /** 임원진 공식 공지. 공지 API로만 보낸다. */
  OFFICIAL_NOTICE("공식 공지");

  private final String name;
}
