package org.sopt.makers.domain.playground.coffeechat.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.core.type.Part;
import org.sopt.makers.domain.playground.coffeechat.CoffeeChat;
import org.sopt.makers.domain.playground.coffeechat.CoffeeChatReview;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicType;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatRepositoryPort;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatReviewRepositoryPort;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatUserPort;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatUserPort.ActivityInfo;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatUserPort.UserDetail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CoffeeChatV2Service {

  private static final int LAST_LEGACY_MAKERS_GENERATION = 4;
  private static final int MAKERS_GENERATION_OFFSET = 30;

  private final CoffeeChatRepositoryPort coffeeChatRepositoryPort;
  private final CoffeeChatReviewRepositoryPort coffeeChatReviewRepositoryPort;
  private final CoffeeChatUserPort coffeeChatUserPort;

  public List<ReviewResult> getRecentReviews() {
    List<CoffeeChatReview> reviews = coffeeChatReviewRepositoryPort.findTop6ByOrderByIdDesc();
    Map<Long, UserDetail> reviewers =
        getUsers(reviews.stream().map(CoffeeChatReview::reviewerId).distinct().toList());
    Map<Long, CoffeeChat> coffeeChats =
        coffeeChatRepositoryPort
            .findAllByIds(reviews.stream().map(CoffeeChatReview::coffeeChatId).distinct().toList())
            .stream()
            .collect(Collectors.toMap(CoffeeChat::id, Function.identity()));

    return reviews.stream()
        .map(
            review -> {
              UserDetail reviewer = reviewers.get(review.reviewerId());
              CoffeeChat coffeeChat = coffeeChats.get(review.coffeeChatId());
              List<ActivityInfo> activities = reviewer == null ? List.of() : reviewer.activities();
              return new ReviewResult(
                  review.id(),
                  review.anonymousProfileImageUrl(),
                  review.nickname(),
                  latestSoptPart(activities),
                  formatActivities(activities),
                  review.content(),
                  coffeeChat == null ? List.of() : topicTitles(coffeeChat));
            })
        .toList();
  }

  private Map<Long, UserDetail> getUsers(List<Long> userIds) {
    return coffeeChatUserPort.getUserDetails(userIds).stream()
        .collect(Collectors.toMap(UserDetail::id, Function.identity()));
  }

  private List<String> topicTitles(CoffeeChat coffeeChat) {
    return coffeeChat.coffeeChatTopicTypes().stream().map(CoffeeChatTopicType::getTitle).toList();
  }

  private String latestSoptPart(List<ActivityInfo> activities) {
    return activities.stream()
        .filter(ActivityInfo::isSopt)
        .max(Comparator.comparingInt(ActivityInfo::generation))
        .map(this::partName)
        .filter(part -> !part.isEmpty())
        .orElse(null);
  }

  private List<String> formatActivities(List<ActivityInfo> activities) {
    return activities.stream()
        .sorted(
            Comparator.comparingInt(this::normalizedGeneration)
                .reversed()
                .thenComparing(a -> !a.isSopt()))
        .map(a -> (a.generation() + "기 " + (a.isSopt() ? partName(a) : "메이커스")).strip())
        .toList();
  }

  // 메이커스 1~4기는 SOPT 31~34기와 같은 시기에 활동했다
  private int normalizedGeneration(ActivityInfo activity) {
    boolean legacyMakers =
        !activity.isSopt() && activity.generation() <= LAST_LEGACY_MAKERS_GENERATION;
    return legacyMakers ? activity.generation() + MAKERS_GENERATION_OFFSET : activity.generation();
  }

  private String partName(ActivityInfo activity) {
    return isBlank(activity.part()) ? "" : Part.fromString(activity.part()).getName();
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  public record ReviewResult(
      Long reviewId,
      String profileImage,
      String nickname,
      String part,
      List<String> soptActivities,
      String content,
      List<String> topicTypeList) {}
}
