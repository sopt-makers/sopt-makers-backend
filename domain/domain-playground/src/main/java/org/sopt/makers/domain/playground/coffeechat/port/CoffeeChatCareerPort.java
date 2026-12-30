package org.sopt.makers.domain.playground.coffeechat.port;

import java.util.List;
import org.sopt.makers.domain.user.port.PlaygroundCoffeeChatCareerPort.CareerInfo;

public interface CoffeeChatCareerPort {

  void replaceAll(Long userId, List<CareerInfo> careers);
}
