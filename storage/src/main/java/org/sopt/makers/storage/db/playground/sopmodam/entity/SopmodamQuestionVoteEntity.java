package org.sopt.makers.storage.db.playground.sopmodam.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestionVote;
import org.sopt.makers.storage.db.common.BaseEntity;

@Entity
@Table(
    name = "sopmodam_question_vote",
    uniqueConstraints =
        @UniqueConstraint(
            name = SopmodamQuestionVoteEntity.ROUND_MEMBER_UNIQUE_CONSTRAINT,
            columnNames = {"round_id", "member_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class SopmodamQuestionVoteEntity extends BaseEntity {

  public static final String ROUND_MEMBER_UNIQUE_CONSTRAINT =
      "uk_sopmodam_question_vote_round_member";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private Long roundId;

  @Column(nullable = false)
  private Long questionId;

  @Column(nullable = false)
  private Long memberId;

  public static SopmodamQuestionVoteEntity from(SopmodamQuestionVote vote) {
    return SopmodamQuestionVoteEntity.builder()
        .id(vote.id())
        .roundId(vote.roundId())
        .questionId(vote.questionId())
        .memberId(vote.memberId())
        .build();
  }
}
