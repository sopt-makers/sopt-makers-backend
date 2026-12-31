package org.sopt.makers.domain.playground.coffeechat.adapter;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatCareerPort;
import org.sopt.makers.domain.user.port.PlaygroundCoffeeChatCareerPort;
import org.sopt.makers.domain.user.port.PlaygroundCoffeeChatCareerPort.CareerInfo;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CoffeeChatCareerAdapter implements CoffeeChatCareerPort {

  private final PlaygroundCoffeeChatCareerPort playgroundCoffeeChatCareerPort;

  @Override
  public void replaceAll(Long userId, List<CareerInfo> careers) {
    playgroundCoffeeChatCareerPort.replaceAll(userId, careers);
  }
}
