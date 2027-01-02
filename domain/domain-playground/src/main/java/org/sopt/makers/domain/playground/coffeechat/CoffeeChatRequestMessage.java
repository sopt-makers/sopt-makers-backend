package org.sopt.makers.domain.playground.coffeechat;

import static org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatFailure.CHIP_OR_MESSAGE_REQUIRED;
import static org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatFailure.INVALID_TOPIC_CHIP;
import static org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatFailure.MESSAGE_REQUIRED;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicChip;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicType;
import org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatException;

public record CoffeeChatRequestMessage(List<CoffeeChatTopicChip> chips, String message) {

  private static final String MESSAGE_ONLY_TITLE = "나누고 싶은 이야기";
  private static final String ADDITIONAL_MESSAGE_TITLE = "추가 메시지";

  public static CoffeeChatRequestMessage of(
      List<CoffeeChatTopicType> receiverTopicTypes, List<String> chipCodes, String message) {
    List<CoffeeChatTopicChip> selectable = CoffeeChatTopicChip.selectableFor(receiverTopicTypes);
    Set<String> codes = chipCodes == null ? Set.of() : new HashSet<>(chipCodes);
    List<CoffeeChatTopicChip> chips =
        selectable.stream().filter(chip -> codes.contains(chip.name())).toList();

    if (chips.size() != codes.size()) {
      throw new CoffeeChatException(INVALID_TOPIC_CHIP);
    }
    if (chips.isEmpty() && isBlank(message)) {
      throw new CoffeeChatException(
          selectable.isEmpty() ? MESSAGE_REQUIRED : CHIP_OR_MESSAGE_REQUIRED);
    }
    return new CoffeeChatRequestMessage(chips, message);
  }

  public String toBody() {
    if (chips.isEmpty()) {
      return section(MESSAGE_ONLY_TITLE, message);
    }
    List<String> sections = new ArrayList<>();
    chips.stream()
        .collect(
            Collectors.groupingBy(
                CoffeeChatTopicChip::getTopicType,
                LinkedHashMap::new,
                Collectors.mapping(CoffeeChatTopicChip::getLabel, Collectors.joining("\n"))))
        .forEach((topicType, labels) -> sections.add(section(topicType.getTitle(), labels)));
    if (!isBlank(message)) {
      sections.add(section(ADDITIONAL_MESSAGE_TITLE, message));
    }
    return String.join("\n\n", sections);
  }

  private static String section(String title, String content) {
    return "[" + title + "]\n" + content;
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
