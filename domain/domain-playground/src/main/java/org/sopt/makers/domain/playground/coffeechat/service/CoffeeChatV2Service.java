package org.sopt.makers.domain.playground.coffeechat.service;

import static org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatFailure.COFFEE_CHAT_NOT_FOUND;
import static org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatFailure.INVALID_COFFEE_CHAT_FILTER;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.core.type.Part;
import org.sopt.makers.domain.playground.coffeechat.CoffeeChat;
import org.sopt.makers.domain.playground.coffeechat.CoffeeChatRequestMessage;
import org.sopt.makers.domain.playground.coffeechat.CoffeeChatReview;
import org.sopt.makers.domain.playground.coffeechat.enums.Career;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatSection;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicChip;
import org.sopt.makers.domain.playground.coffeechat.enums.CoffeeChatTopicType;
import org.sopt.makers.domain.playground.coffeechat.enums.WorkExperience;
import org.sopt.makers.domain.playground.coffeechat.exception.CoffeeChatException;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatHistoryRepositoryPort;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatRepositoryPort;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatReviewRepositoryPort;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatSmsPort;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatUserPort;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatUserPort.ActivityInfo;
import org.sopt.makers.domain.playground.coffeechat.port.CoffeeChatUserPort.CareerDetail;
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
  private final CoffeeChatHistoryRepositoryPort coffeeChatHistoryRepositoryPort;
  private final CoffeeChatReviewRepositoryPort coffeeChatReviewRepositoryPort;
  private final CoffeeChatUserPort coffeeChatUserPort;
  private final CoffeeChatSmsPort coffeeChatSmsPort;
  private final Clock clock;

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

  public List<CardResult> getCoffeeChats(
      Long userId, String section, String topicType, String career, String part, String search) {
    CoffeeChatSection sectionFilter = parseFilter(section, CoffeeChatSection::fromTitle);
    CoffeeChatTopicType topicTypeFilter = parseFilter(topicType, CoffeeChatTopicType::fromTitle);
    WorkExperience careerFilter = parseFilter(career, WorkExperience::fromTitle);

    List<CoffeeChat> coffeeChats =
        coffeeChatRepositoryPort.findAllVisibleTo(userId).stream()
            .filter(c -> sectionFilter == null || c.sections().contains(sectionFilter))
            .filter(
                c -> topicTypeFilter == null || c.coffeeChatTopicTypes().contains(topicTypeFilter))
            .filter(c -> careerFilter == null || careerFilter.includes(c.career()))
            .sorted(Comparator.comparing(c -> !c.isMine(userId)))
            .toList();
    Map<Long, UserDetail> users = getUsers(coffeeChats.stream().map(CoffeeChat::memberId).toList());
    LocalDateTime now = LocalDateTime.now(clock);

    return coffeeChats.stream()
        .filter(c -> users.containsKey(c.memberId()))
        .filter(c -> isBlank(part) || hasPart(users.get(c.memberId()), part))
        .filter(c -> isBlank(search) || matchesSearch(users.get(c.memberId()), search))
        .map(c -> toCard(c, users.get(c.memberId()), userId, now))
        .toList();
  }

  public SummaryResult getCoffeeChatSummary(Long userId, Long memberId) {
    CoffeeChat coffeeChat =
        coffeeChatRepositoryPort
            .findByMemberId(memberId)
            .filter(c -> c.isCoffeeChatActivate() || c.isMine(userId))
            .orElseThrow(() -> new CoffeeChatException(COFFEE_CHAT_NOT_FOUND));
    UserDetail user = coffeeChatUserPort.getUserDetail(memberId);

    return new SummaryResult(
        memberId,
        coffeeChat.coffeeChatBio(),
        user.profileImage(),
        user.name(),
        workExperienceTitle(coffeeChat.career()),
        organization(user),
        companyJob(user),
        blankToNull(coffeeChat.introduction()),
        coffeeChat.sections().stream().map(CoffeeChatSection::getTitle).toList(),
        topicTitles(coffeeChat),
        coffeeChat.topic(),
        coffeeChat.meetingType().getTitle(),
        blankToNull(coffeeChat.guideline()),
        coffeeChat.isMine(userId),
        !coffeeChat.isCoffeeChatActivate(),
        CoffeeChatTopicChip.selectableFor(coffeeChat.coffeeChatTopicTypes()));
  }

  @Transactional
  public void sendCoffeeChatRequest(
      Long senderId, Long receiverId, String senderPhone, List<String> chipCodes, String message) {
    CoffeeChat coffeeChat =
        coffeeChatRepositoryPort
            .findByMemberId(receiverId)
            .filter(CoffeeChat::isCoffeeChatActivate)
            .orElseThrow(() -> new CoffeeChatException(COFFEE_CHAT_NOT_FOUND));
    String body =
        CoffeeChatRequestMessage.of(coffeeChat.coffeeChatTopicTypes(), chipCodes, message).toBody();
    UserDetail sender = coffeeChatUserPort.getUserDetail(senderId);
    UserDetail receiver = coffeeChatUserPort.getUserDetail(receiverId);

    // 문자는 되돌릴 수 없으므로 이력을 먼저 저장하고, 발송이 실패하면 이력도 롤백한다
    coffeeChatHistoryRepositoryPort.save(receiverId, senderId, body);
    coffeeChatSmsPort.sendRequest(
        sender.name(),
        String.join(", ", formatActivities(sender.activities())),
        body,
        senderId,
        senderPhone,
        receiver.phone());
  }

  private CardResult toCard(
      CoffeeChat coffeeChat, UserDetail user, Long userId, LocalDateTime now) {
    return new CardResult(
        coffeeChat.memberId(),
        coffeeChat.coffeeChatBio(),
        topicTitles(coffeeChat),
        user.profileImage(),
        user.name(),
        workExperienceTitle(coffeeChat.career()),
        organization(user),
        companyJob(user),
        formatActivities(user.activities()),
        coffeeChat.isNew(now),
        coffeeChat.isMine(userId),
        !coffeeChat.isCoffeeChatActivate());
  }

  private Map<Long, UserDetail> getUsers(List<Long> userIds) {
    return coffeeChatUserPort.getUserDetails(userIds).stream()
        .collect(Collectors.toMap(UserDetail::id, Function.identity()));
  }

  private <T> T parseFilter(String value, Function<String, T> parser) {
    if (isBlank(value)) {
      return null;
    }
    try {
      return parser.apply(value);
    } catch (IllegalArgumentException e) {
      throw new CoffeeChatException(INVALID_COFFEE_CHAT_FILTER);
    }
  }

  private boolean hasPart(UserDetail user, String part) {
    return user.activities().stream().anyMatch(a -> part.equalsIgnoreCase(partName(a)));
  }

  private boolean matchesSearch(UserDetail user, String search) {
    return Stream.concat(Stream.of(user.name()), user.companyNames().stream())
            .anyMatch(value -> value.contains(search))
        || (user.university() != null && user.university().contains(search));
  }

  private String organization(UserDetail user) {
    return user.lastCareer().map(CareerDetail::companyName).orElse(user.university());
  }

  private String companyJob(UserDetail user) {
    return user.lastCareer().map(CareerDetail::title).orElse(null);
  }

  private String workExperienceTitle(Career career) {
    return WorkExperience.from(career).map(WorkExperience::getTitle).orElse(null);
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

  private static String blankToNull(String value) {
    return isBlank(value) ? null : value;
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

  public record CardResult(
      Long memberId,
      String bio,
      List<String> topicTypeList,
      String profileImage,
      String name,
      String career,
      String organization,
      String companyJob,
      List<String> soptActivities,
      boolean isNew,
      boolean isMine,
      boolean isBlind) {}

  public record SummaryResult(
      Long memberId,
      String bio,
      String profileImage,
      String name,
      String career,
      String organization,
      String companyJob,
      String introduction,
      List<String> sections,
      List<String> topicTypeList,
      String topic,
      String meetingType,
      String guideline,
      boolean isMine,
      boolean isBlind,
      List<CoffeeChatTopicChip> topicChips) {}
}
