package org.sopt.makers.domain.app.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.sopt.makers.domain.app.notification.NotificationCategory.OFFICIAL_NOTICE;
import static org.sopt.makers.domain.app.notification.NotificationType.SEND;
import static org.sopt.makers.domain.app.notification.exception.NotificationFailure.NOT_FOUND_NOTIFICATION;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.app.notification.Notification;
import org.sopt.makers.domain.app.notification.exception.NotificationException;
import org.sopt.makers.domain.app.notification.service.OfficialNoticeMemberService.Member;
import org.sopt.makers.domain.app.notification.service.OfficialNoticeMemberService.Members;
import org.sopt.makers.domain.app.notification.support.InMemoryNotificationRepositoryPort;
import org.sopt.makers.domain.user.NoticeMemberProfile;
import org.sopt.makers.domain.user.port.AppNotificationUserPort;

@DisplayName("OfficialNoticeMemberService 테스트")
class OfficialNoticeMemberServiceTest {

  private static final Long NOTICE_ID = 4242L;
  private static final Long ME = 10L;

  private InMemoryNotificationRepositoryPort notificationRepositoryPort;
  private FakeAppNotificationUserPort userPort;
  private OfficialNoticeMemberService officialNoticeMemberService;

  @BeforeEach
  void setUp() {
    notificationRepositoryPort = new InMemoryNotificationRepositoryPort();
    userPort = new FakeAppNotificationUserPort();
    officialNoticeMemberService =
        new OfficialNoticeMemberService(notificationRepositoryPort, userPort);
  }

  @Test
  @DisplayName("수신자를 읽은 멤버와 안 읽은 멤버로 나눈다")
  void splitsRecipientsByRead() {
    receive(ME, true);
    receive(20L, false);
    userPort.add(ME, "김솝트", "서버");
    userPort.add(20L, "이솝트", "기획");

    Members members = officialNoticeMemberService.getMembers(ME, NOTICE_ID);

    assertThat(members.readMembers())
        .containsExactly(new Member(ME, "김솝트", "https://img/10.png", "서버"));
    assertThat(members.unreadMembers())
        .containsExactly(new Member(20L, "이솝트", "https://img/20.png", "기획"));
  }

  @Test
  @DisplayName("같은 공지의 알림이 여러 건이면 한 번만 세고, 하나라도 읽었으면 읽은 멤버다")
  void countsRecipientOnceAcrossReminders() {
    receive(ME, false);
    receive(20L, false);
    receive(20L, true);
    userPort.add(ME, "김솝트", "서버");
    userPort.add(20L, "이솝트", "기획");

    Members members = officialNoticeMemberService.getMembers(ME, NOTICE_ID);

    assertThat(members.readMembers()).extracting(Member::userId).containsExactly(20L);
    assertThat(members.unreadMembers()).extracting(Member::userId).containsExactly(ME);
  }

  @Test
  @DisplayName("본인, 한글 이름, 나머지 이름 순으로 정렬하고 이름이 같으면 유저 아이디 순이다")
  void sortsMembers() {
    receive(35L, false);
    receive(31L, false);
    receive(32L, false);
    receive(34L, false);
    receive(33L, false);
    receive(ME, false);
    userPort.add(31L, "Alex", "디자인");
    userPort.add(32L, "하솝트", "웹");
    userPort.add(33L, "가솝트", "iOS");
    userPort.add(34L, "가솝트", "안드로이드");
    userPort.add(ME, "Zoe", "서버");

    Members members = officialNoticeMemberService.getMembers(ME, NOTICE_ID);

    assertThat(members.unreadMembers())
        .extracting(Member::userId)
        .containsExactly(ME, 33L, 34L, 32L, 31L, 35L);
  }

  @Test
  @DisplayName("읽은 멤버 목록도 같은 순서로 정렬한다")
  void sortsReadMembersToo() {
    receive(35L, true);
    receive(31L, true);
    receive(32L, true);
    receive(ME, true);
    userPort.add(31L, "Alex", "디자인");
    userPort.add(32L, "하솝트", "웹");
    userPort.add(ME, "Zoe", "서버");

    Members members = officialNoticeMemberService.getMembers(ME, NOTICE_ID);

    assertThat(members.readMembers()).extracting(Member::userId).containsExactly(ME, 32L, 31L, 35L);
  }

  @Test
  @DisplayName("유저 정보를 찾지 못한 수신자도 집계에서 빼지 않는다")
  void keepsRecipientWithoutProfile() {
    receive(ME, true);
    receive(20L, true);
    userPort.add(ME, "김솝트", "서버");

    Members members = officialNoticeMemberService.getMembers(ME, NOTICE_ID);

    assertThat(members.readMembers())
        .containsExactly(
            new Member(ME, "김솝트", "https://img/10.png", "서버"), new Member(20L, null, null, null));
  }

  @Test
  @DisplayName("공지를 받지 않은 유저도 조회할 수 있고 어느 목록에도 들어가지 않는다")
  void allowsRequesterWhoIsNotRecipient() {
    receive(20L, true);
    receive(21L, false);

    Members members = officialNoticeMemberService.getMembers(ME, NOTICE_ID);

    assertThat(members.readMembers()).extracting(Member::userId).containsExactly(20L);
    assertThat(members.unreadMembers()).extracting(Member::userId).containsExactly(21L);
  }

  @Test
  @DisplayName("공지의 알림 기록이 하나도 없으면 NOT_FOUND_NOTIFICATION 예외가 발생한다")
  void throwsWhenNoticeHasNoRecipient() {
    assertThatThrownBy(() -> officialNoticeMemberService.getMembers(ME, NOTICE_ID))
        .isInstanceOf(NotificationException.class)
        .extracting("error")
        .isEqualTo(NOT_FOUND_NOTIFICATION);
  }

  @Test
  @DisplayName("확인 인원수는 알림을 하나라도 읽은 유저 수이고 유저 정보는 조회하지 않는다")
  void countsReadMembers() {
    receive(ME, true);
    receive(ME, true);
    receive(20L, false);
    receive(21L, true);

    assertThat(officialNoticeMemberService.getReadCount(NOTICE_ID)).isEqualTo(2L);
    assertThat(userPort.profileLookups).isZero();
  }

  @Test
  @DisplayName("공지의 알림 기록이 없어도 확인 인원수는 예외 없이 0이다")
  void countsZeroWhenNoticeHasNoRecipient() {
    assertThat(officialNoticeMemberService.getReadCount(NOTICE_ID)).isZero();
  }

  private void receive(Long userId, boolean isRead) {
    notificationRepositoryPort.add(
        new Notification(
            null,
            userId,
            "alarm-1",
            "제목",
            "내용",
            SEND,
            OFFICIAL_NOTICE,
            null,
            null,
            NOTICE_ID,
            isRead,
            null,
            null));
  }

  private static final class FakeAppNotificationUserPort implements AppNotificationUserPort {

    private final Map<Long, NoticeMemberProfile> profiles = new LinkedHashMap<>();
    private int profileLookups;

    void add(Long userId, String name, String part) {
      profiles.put(
          userId, new NoticeMemberProfile(userId, name, "https://img/" + userId + ".png", part));
    }

    @Override
    public List<Long> findAllUserIds() {
      return List.copyOf(profiles.keySet());
    }

    @Override
    public List<NoticeMemberProfile> findNoticeMemberProfiles(Collection<Long> userIds) {
      profileLookups++;
      return userIds.stream().filter(profiles::containsKey).map(profiles::get).toList();
    }
  }
}
