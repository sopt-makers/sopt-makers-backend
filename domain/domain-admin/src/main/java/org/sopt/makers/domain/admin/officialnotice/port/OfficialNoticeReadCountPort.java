package org.sopt.makers.domain.admin.officialnotice.port;

import java.util.Collection;
import java.util.Map;

/** 공지 확인 인원. 앱 알림함(앱팀 소유)을 읽기만 한다. */
public interface OfficialNoticeReadCountPort {

  /**
   * 공지별로 알림함 행을 하나라도 읽은 사용자 수. 첫 발송과 리마인드 중 어느 쪽을 읽어도 확인으로 센다(앱의 확인 멤버 조회와 같은 기준). 읽은 사용자가 없는 공지는
   * 결과에 없다.
   */
  Map<Long, Long> countReaders(Collection<Long> noticeIds);
}
