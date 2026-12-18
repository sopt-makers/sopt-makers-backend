package org.sopt.makers.storage.db.crew.adapter;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.hibernate.query.criteria.JpaExpression;
import org.sopt.makers.core.pagination.PageQuery;
import org.sopt.makers.core.pagination.PageResult;
import org.sopt.makers.domain.crew.meeting.Meeting;
import org.sopt.makers.domain.crew.meeting.MeetingCategory;
import org.sopt.makers.domain.crew.meeting.MeetingSearchCondition;
import org.sopt.makers.domain.crew.meeting.MeetingStatus;
import org.sopt.makers.domain.crew.meeting.port.MeetingRepositoryPort;
import org.sopt.makers.storage.db.common.PageMapper;
import org.sopt.makers.storage.db.crew.entity.MeetingEntity;
import org.sopt.makers.storage.db.crew.entity.MeetingTagEntity;
import org.sopt.makers.storage.db.crew.repository.MeetingJpaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeetingRepositoryAdapter implements MeetingRepositoryPort {

  private final MeetingJpaRepository meetingJpaRepository;

  @Transactional
  @Override
  public Meeting save(Meeting meeting) {
    return meetingJpaRepository.save(MeetingEntity.fromDomain(meeting)).toDomain();
  }

  @Override
  public Optional<Meeting> findById(Long meetingId) {
    return meetingJpaRepository
        .findById(meetingId)
        .filter(m -> m.getCategory() != MeetingCategory.DINING)
        .map(MeetingEntity::toDomain);
  }

  @Transactional
  @Override
  public Optional<Meeting> findByIdForUpdate(Long meetingId) {
    return meetingJpaRepository
        .findByIdForUpdate(meetingId)
        .filter(m -> m.getCategory() != MeetingCategory.DINING)
        .map(MeetingEntity::toDomain);
  }

  @Override
  public List<Meeting> findAllByIds(List<Long> meetingIds) {
    if (meetingIds == null || meetingIds.isEmpty()) {
      return List.of();
    }
    return meetingJpaRepository.findAllById(meetingIds).stream()
        .filter(m -> m.getCategory() != MeetingCategory.DINING)
        .map(MeetingEntity::toDomain)
        .toList();
  }

  @Override
  public Optional<Long> findFirstIdByTitle(String title) {
    return meetingJpaRepository
        .findFirstByTitleAndCategoryNotOrderByIdDesc(title, MeetingCategory.DINING)
        .map(MeetingEntity::getId);
  }

  @Override
  public Optional<Long> findFirstIdByTitleContaining(String title) {
    return meetingJpaRepository
        .findFirstByTitleContainingAndCategoryNotOrderByIdDesc(title, MeetingCategory.DINING)
        .map(MeetingEntity::getId);
  }

  @Override
  public PageResult<Meeting> findAll(PageQuery pageQuery) {
    return PageMapper.toPageResult(
        meetingJpaRepository.findAll(excludeDining(), PageMapper.toPageable(pageQuery)),
        MeetingEntity::toDomain);
  }

  @Override
  public PageResult<Meeting> search(MeetingSearchCondition condition, PageQuery pageQuery) {
    Sort sort = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
    return PageMapper.toPageResult(
        meetingJpaRepository.findAll(
            toSpecification(condition), PageMapper.toPageable(pageQuery, sort)),
        MeetingEntity::toDomain);
  }

  @Override
  public PageResult<Meeting> findAllByLeaderUserId(Long userId, PageQuery pageQuery) {
    return PageMapper.toPageResult(
        meetingJpaRepository.findAllByLeaderUserId(userId, PageMapper.toPageable(pageQuery)),
        MeetingEntity::toDomain);
  }

  @Override
  public PageResult<Meeting> findAllByMemberUserId(Long userId, PageQuery pageQuery) {
    Sort sort = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
    return PageMapper.toPageResult(
        meetingJpaRepository.findAllByMemberUserId(userId, PageMapper.toPageable(pageQuery, sort)),
        MeetingEntity::toDomain);
  }

  @Override
  public PageResult<Meeting> findAllByMeetingDemandId(Long meetingDemandId, PageQuery pageQuery) {
    Sort sort = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
    return PageMapper.toPageResult(
        meetingJpaRepository.findAllByMeetingDemandId(
            meetingDemandId, PageMapper.toPageable(pageQuery, sort)),
        MeetingEntity::toDomain);
  }

  @Override
  public long countByMeetingDemandId(Long meetingDemandId) {
    return meetingJpaRepository.countByMeetingDemandId(meetingDemandId);
  }

  @Transactional
  @Override
  public void clearMeetingDemandId(Long meetingDemandId) {
    meetingJpaRepository.clearMeetingDemandId(meetingDemandId);
  }

  @Transactional
  @Override
  public void delete(Meeting meeting) {
    meetingJpaRepository.delete(MeetingEntity.fromDomain(meeting));
  }

  private Specification<MeetingEntity> excludeDining() {
    return (root, query, cb) -> cb.notEqual(root.get("category"), MeetingCategory.DINING);
  }

  private Specification<MeetingEntity> toSpecification(MeetingSearchCondition condition) {
    Specification<MeetingEntity> specification = excludeDining();
    if (condition.search() != null) {
      String keyword = "%" + condition.search().toLowerCase(Locale.ROOT) + "%";
      specification =
          specification.and(
              (root, query, criteriaBuilder) ->
                  criteriaBuilder.or(
                      criteriaBuilder.like(criteriaBuilder.lower(root.get("title")), keyword),
                      criteriaBuilder.like(criteriaBuilder.lower(root.get("subTitle")), keyword),
                      criteriaBuilder.like(
                          criteriaBuilder.lower(root.get("description")), keyword)));
    }
    if (!condition.categories().isEmpty()) {
      specification =
          specification.and((root, q, cb) -> root.get("category").in(condition.categories()));
    }
    if (!condition.statuses().isEmpty()) {
      specification =
          specification.and(
              Specification.anyOf(
                  condition.statuses().stream()
                      .map(status -> statusSpecification(status, condition.now()))
                      .toList()));
    }
    if (condition.activeGeneration() != null) {
      specification =
          specification.and(
              (root, q, cb) ->
                  cb.and(
                      cb.isTrue(root.get("canJoinOnlyActiveGeneration")),
                      cb.equal(root.get("targetActiveGeneration"), condition.activeGeneration())));
    }
    if (!condition.joinableParts().isEmpty()) {
      specification =
          specification.and(
              (root, q, cb) ->
                  containsAny(cb, root.get("joinableParts"), condition.joinableParts()));
    }
    if (!condition.keywords().isEmpty()) {
      specification =
          specification.and(
              (root, q, cb) -> {
                var matches = q.subquery(Integer.class);
                var tag = matches.from(MeetingTagEntity.class);
                matches
                    .select(cb.literal(1))
                    .where(
                        cb.equal(tag.get("meetingId"), root.get("id")),
                        containsAny(cb, tag.get("meetingKeywordTypes"), condition.keywords()));
                return cb.exists(matches);
              });
    }
    return specification;
  }

  // 두 컬럼은 enum 이름 배열을 JSON 문자열로 저장한다. 따옴표까지 비교해 부분 일치를 방지한다.
  private Predicate containsAny(
      CriteriaBuilder cb, Path<?> column, List<? extends Enum<?>> values) {
    var text = ((JpaExpression<?>) column).cast(String.class);
    return cb.or(
        values.stream()
            .map(value -> cb.gt(cb.locate(text, "\"" + value.name() + "\""), 0))
            .toArray(Predicate[]::new));
  }

  private Specification<MeetingEntity> statusSpecification(
      MeetingStatus status, LocalDateTime now) {
    return switch (status) {
      case BEFORE_START ->
          (root, query, criteriaBuilder) -> criteriaBuilder.greaterThan(root.get("startDate"), now);
      case APPLY_ABLE ->
          (root, query, criteriaBuilder) ->
              criteriaBuilder.and(
                  criteriaBuilder.lessThanOrEqualTo(root.get("startDate"), now),
                  criteriaBuilder.greaterThan(root.get("endDate"), now));
      case RECRUITMENT_COMPLETE ->
          (root, query, criteriaBuilder) ->
              criteriaBuilder.lessThanOrEqualTo(root.get("endDate"), now);
    };
  }

  @Override
  public List<Meeting> findRecruiting(LocalDateTime now) {
    return meetingJpaRepository
        .findAll(
            toSpecification(
                new MeetingSearchCondition(
                    null,
                    List.of(),
                    List.of(MeetingStatus.APPLY_ABLE),
                    List.of(),
                    List.of(),
                    null,
                    now)),
            Sort.by("id").descending())
        .stream()
        .map(MeetingEntity::toDomain)
        .toList();
  }
}
