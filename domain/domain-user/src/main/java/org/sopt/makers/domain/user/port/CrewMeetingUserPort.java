package org.sopt.makers.domain.user.port;

import java.util.List;
import java.util.Optional;
import org.sopt.makers.domain.user.User;

public interface CrewMeetingUserPort {

  Optional<User> findWithActivitiesById(Long userId);

  List<User> findAllWithActivitiesByIds(List<Long> userIds);

  List<Long> findAllUserIds();
}
