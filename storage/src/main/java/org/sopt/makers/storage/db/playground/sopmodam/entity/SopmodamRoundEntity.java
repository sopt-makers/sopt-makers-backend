package org.sopt.makers.storage.db.playground.sopmodam.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import org.sopt.makers.domain.playground.sopmodam.SopmodamRound;
import org.sopt.makers.storage.db.common.BaseEntity;

@Entity
@Table(name = "sopmodam_round")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class SopmodamRoundEntity extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private Integer generation;

  @Column(nullable = false)
  private String eventName;

  @Column(nullable = false)
  private LocalDateTime voteStartAt;

  @Column(nullable = false)
  private LocalDateTime voteEndAt;

  private Long selectedQuestionId;

  @Column(nullable = false)
  private LocalDateTime answerEndAt;

  private LocalDateTime revealEndAt;

  public static SopmodamRoundEntity from(SopmodamRound round) {
    return SopmodamRoundEntity.builder()
        .id(round.id())
        .generation(round.generation())
        .eventName(round.eventName())
        .voteStartAt(round.voteStartAt())
        .voteEndAt(round.voteEndAt())
        .selectedQuestionId(round.selectedQuestionId())
        .answerEndAt(round.answerEndAt())
        .revealEndAt(round.revealEndAt())
        .build();
  }

  public SopmodamRound toDomain() {
    return new SopmodamRound(
        id,
        generation,
        eventName,
        voteStartAt,
        voteEndAt,
        selectedQuestionId,
        answerEndAt,
        revealEndAt);
  }

  public void update(
      Integer generation,
      String eventName,
      LocalDateTime voteStartAt,
      LocalDateTime voteEndAt,
      LocalDateTime answerEndAt,
      LocalDateTime revealEndAt) {
    this.generation = generation;
    this.eventName = eventName;
    this.voteStartAt = voteStartAt;
    this.voteEndAt = voteEndAt;
    this.answerEndAt = answerEndAt;
    this.revealEndAt = revealEndAt;
  }

  public void selectQuestion(Long questionId) {
    this.selectedQuestionId = questionId;
  }
}
