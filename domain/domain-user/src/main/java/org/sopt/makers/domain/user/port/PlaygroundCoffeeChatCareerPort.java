package org.sopt.makers.domain.user.port;

import java.util.List;

public interface PlaygroundCoffeeChatCareerPort {

  void replaceAll(Long userId, List<CareerInfo> careers);

  record CareerInfo(
      String companyName, String title, Boolean isCurrent, String startDate, String endDate) {}
}
