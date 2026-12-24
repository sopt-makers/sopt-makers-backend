package org.sopt.makers.storage.db.admin.adapter;

import static org.sopt.makers.storage.db.app.notification.entity.QAppNotificationEntity.appNotificationEntity;

import com.querydsl.core.Tuple;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.admin.officialnotice.port.OfficialNoticeReadCountPort;
import org.sopt.makers.domain.app.notification.NotificationCategory;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * 앱팀의 app_notifications를 읽기만 한다. 앱의 확인 멤버 조회({@code
 * AppNotificationJpaRepository.findNoticeRecipientReadCounts})와 같이 공지 카테고리 행만 보고, 사용자별로 한 행이라도 읽었으면
 * 확인으로 센다. notice_id 부분 인덱스(V9)를 쓸 수 있다.
 */
@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OfficialNoticeReadCountAdapter implements OfficialNoticeReadCountPort {

  private final JPAQueryFactory queryFactory;

  @Override
  public Map<Long, Long> countReaders(Collection<Long> noticeIds) {
    if (noticeIds.isEmpty()) {
      return Map.of();
    }
    NumberExpression<Long> readers = appNotificationEntity.userId.countDistinct();
    return queryFactory
        .select(appNotificationEntity.noticeId, readers)
        .from(appNotificationEntity)
        .where(
            appNotificationEntity.noticeId.in(noticeIds),
            appNotificationEntity.category.eq(NotificationCategory.OFFICIAL_NOTICE),
            appNotificationEntity.isRead.isTrue())
        .groupBy(appNotificationEntity.noticeId)
        .fetch()
        .stream()
        .collect(
            Collectors.toMap(
                row -> row.get(appNotificationEntity.noticeId), (Tuple row) -> row.get(readers)));
  }
}
