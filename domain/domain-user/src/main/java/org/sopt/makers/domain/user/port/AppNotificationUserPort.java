package org.sopt.makers.domain.user.port;

import java.util.Collection;
import java.util.List;
import org.sopt.makers.domain.user.NoticeMemberProfile;

public interface AppNotificationUserPort {

  List<Long> findAllUserIds();

  List<NoticeMemberProfile> findNoticeMemberProfiles(Collection<Long> userIds);
}
