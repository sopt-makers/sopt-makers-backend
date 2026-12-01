package org.sopt.makers.domain.admin.alarm.port;

import java.time.LocalDateTime;
import org.sopt.makers.domain.admin.alarm.Alarm;

public interface AlarmScheduleSenderPort {

  void send(Alarm alarm);

  /**
   * 발송 전 예약 알림의 내용이나 시각을 바꾼다. 스케줄 이름에 발송 시각이 들어가므로, 시각이 같으면 같은 스케줄을 덮어쓰고 시각이 바뀌면 새 스케줄을 만든 뒤 옛 스케줄을
   * 지운다. 옛 스케줄 삭제가 실패하면 새 스케줄을 되돌려 두 번 발송되지 않게 한다.
   */
  void reschedule(Alarm alarm, LocalDateTime previousIntendedAt);
}
