package org.sopt.makers.storage.db.admin.entity;

import static lombok.AccessLevel.PRIVATE;
import static lombok.AccessLevel.PROTECTED;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.sopt.makers.domain.admin.alarm.Alarm;
import org.sopt.makers.domain.admin.alarm.AlarmCategory;
import org.sopt.makers.domain.admin.alarm.AlarmContent;
import org.sopt.makers.domain.admin.alarm.AlarmLinkType;
import org.sopt.makers.domain.admin.alarm.AlarmSendAction;
import org.sopt.makers.domain.admin.alarm.AlarmStatus;
import org.sopt.makers.domain.admin.alarm.AlarmTarget;
import org.sopt.makers.domain.admin.alarm.AlarmTargetPart;
import org.sopt.makers.domain.admin.alarm.AlarmTargetType;
import org.sopt.makers.domain.admin.alarm.AlarmType;
import org.sopt.makers.storage.db.admin.converter.StringListConverter;
import org.sopt.makers.storage.db.common.BaseEntity;

@Entity
@Getter
@NoArgsConstructor(access = PROTECTED)
@Table(name = "alarms")
public class AlarmEntity extends BaseEntity {

  @Id
  @Column(name = "id")
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Setter(value = PROTECTED)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private AlarmStatus status;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private AlarmType type;

  @Enumerated(EnumType.STRING)
  @Column(name = "action", nullable = false)
  private AlarmSendAction sendAction;

  @Enumerated(EnumType.STRING)
  @Column(name = "part", nullable = false)
  private AlarmTargetPart targetPart;

  @Enumerated(EnumType.STRING)
  @Column(name = "target_type", nullable = false)
  private AlarmTargetType targetType;

  @Column(name = "generation")
  private Integer generation;

  @Column(name = "targets", columnDefinition = "TEXT")
  @Convert(converter = StringListConverter.class)
  private List<String> targetIds;

  @Enumerated(EnumType.STRING)
  @Column(name = "category", nullable = false)
  private AlarmCategory category;

  @Column(name = "title", nullable = false)
  private String title;

  @Column(name = "content", columnDefinition = "TEXT")
  private String content;

  @Column(name = "link_path", columnDefinition = "TEXT")
  private String linkPath;

  @Enumerated(EnumType.STRING)
  @Column(name = "link_type", nullable = false)
  private AlarmLinkType linkType;

  @Column(name = "intended_at")
  private LocalDateTime intendedAt;

  @Column(name = "send_at")
  private LocalDateTime sendAt;

  /** 공식 공지의 발송(첫 발송·리마인드)이면 공지 ID, 일반 알림이면 null. 첫 발송은 공지당 하나다(부분 UNIQUE, is_reminder = false). */
  @Column(name = "notice_id")
  private Long noticeId;

  /** 공식 공지의 리마인드 발송이면 true. 첫 발송만 공지당 하나다(uk_alarms_notice_id는 false 행만 본다). */
  @Column(name = "is_reminder", nullable = false)
  private boolean isReminder;

  @Builder(access = PRIVATE)
  private AlarmEntity(
      AlarmStatus status,
      AlarmType type,
      AlarmSendAction sendAction,
      AlarmTargetPart targetPart,
      AlarmTargetType targetType,
      Integer generation,
      List<String> targetIds,
      AlarmCategory category,
      String title,
      String content,
      String linkPath,
      AlarmLinkType linkType,
      LocalDateTime intendedAt,
      LocalDateTime sendAt,
      Long noticeId,
      boolean isReminder) {
    this.status = status;
    this.type = type;
    this.sendAction = sendAction;
    this.targetPart = targetPart;
    this.targetType = targetType;
    this.generation = generation;
    this.targetIds = targetIds;
    this.category = category;
    this.title = title;
    this.content = content;
    this.linkPath = linkPath;
    this.linkType = linkType;
    this.intendedAt = intendedAt;
    this.sendAt = sendAt;
    this.noticeId = noticeId;
    this.isReminder = isReminder;
  }

  public static AlarmEntity from(Alarm alarm) {
    AlarmTarget target = alarm.target();
    AlarmContent content = alarm.content();
    return AlarmEntity.builder()
        .status(alarm.status())
        .type(alarm.type())
        .sendAction(target.sendAction())
        .targetPart(target.targetPart())
        .targetType(target.targetType())
        .generation(target.generation())
        .targetIds(target.targetIds())
        .category(content.category())
        .title(content.title())
        .content(content.content())
        .linkPath(content.linkPath())
        .linkType(content.linkType())
        .intendedAt(alarm.intendedAt())
        .sendAt(alarm.sendAt())
        .noticeId(alarm.noticeId())
        .isReminder(alarm.isReminder())
        .build();
  }

  public Alarm toDomain() {
    AlarmTarget target = new AlarmTarget(sendAction, targetPart, targetType, generation, targetIds);
    AlarmContent alarmContent = new AlarmContent(category, title, content, linkPath, linkType);
    return new Alarm(
        id,
        status,
        type,
        target,
        alarmContent,
        intendedAt,
        sendAt,
        getCreatedAt(),
        noticeId,
        isReminder);
  }

  /**
   * 저장된 알림의 변경을 반영한다. 상태와 발송 시각, 그리고 발송 전 예약 공지의 수정(푸시 문구, 예약 시각)이 대상이다. 발송 대상, 공지 연결, 리마인드 여부는 바꾸지
   * 않는다.
   */
  public void apply(Alarm alarm) {
    AlarmContent alarmContent = alarm.content();
    this.status = alarm.status();
    this.sendAt = alarm.sendAt();
    this.intendedAt = alarm.intendedAt();
    this.category = alarmContent.category();
    this.title = alarmContent.title();
    this.content = alarmContent.content();
    this.linkPath = alarmContent.linkPath();
    this.linkType = alarmContent.linkType();
  }
}
