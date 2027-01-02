package org.sopt.makers.clients.sms;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.playground.coffeechat.enums.ChatCategory;

class CoffeeChatSmsAdapterTest {

  private static final String FOOTER =
      "\n\n[멤버 프로필 링크]\nhttps://playground.sopt.org/members/100"
          + "\n\n나의 조언이 용기 낸 SOPT 동료에게 큰 도움이 될 수 있어요. "
          + "\n쪽지에 응하신다면 아래 동료의 전화번호로 직접 연락해 주세요."
          + "\n\n[연락처] 01012341234";

  private final GabiaClient gabiaClient = mock(GabiaClient.class);
  private final CoffeeChatSmsAdapter adapter = new CoffeeChatSmsAdapter(gabiaClient);

  @Test
  @DisplayName("v1 쪽지 문구는 그대로 유지한다")
  void keepsV1Message() {
    adapter.send(
        "김솝트", "36기 서버", ChatCategory.FRIENDSHIP, "안녕하세요", 100L, "01012341234", "01000000000");

    verify(gabiaClient)
        .send(
            "01000000000",
            "[SOPT makers] 쪽지가 도착했어요!\n\n[이름] 김솝트\n[파트] 36기 서버\n[주제] 친목\n[이런 내용이 궁금해요]\n안녕하세요"
                + FOOTER);
  }

  @Test
  @DisplayName("커피챗 제안은 주제와 멤버 프로필 링크 사이에 제안 본문을 넣는다")
  void sendsRequest() {
    adapter.sendRequest(
        "김솝트", "36기 서버", "[면접]\n면접 준비 방법이 궁금해요", 100L, "01012341234", "01000000000");

    verify(gabiaClient)
        .send(
            "01000000000",
            "[SOPT makers] 쪽지가 도착했어요!\n\n[이름] 김솝트\n[파트] 36기 서버\n[주제] 커피챗\n\n[면접]\n면접 준비 방법이 궁금해요"
                + FOOTER);
  }
}
