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
import org.sopt.makers.domain.playground.sopmodam.SopmodamAnswer;
import org.sopt.makers.storage.db.common.BaseEntity;

@Entity
@Table(
    name = "sopmodam_answer",
    uniqueConstraints =
        @UniqueConstraint(
            name = SopmodamAnswerEntity.QUESTION_MEMBER_UNIQUE_CONSTRAINT,
            columnNames = {"question_id", "member_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class SopmodamAnswerEntity extends BaseEntity {

  public static final String QUESTION_MEMBER_UNIQUE_CONSTRAINT =
      "uk_sopmodam_answer_question_member";

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private Long questionId;

  @Column(nullable = false)
  private Long memberId;

  @Column(nullable = false, length = 500)
  private String content;

  public static SopmodamAnswerEntity from(SopmodamAnswer answer) {
    return SopmodamAnswerEntity.builder()
        .id(answer.id())
        .questionId(answer.questionId())
        .memberId(answer.memberId())
        .content(answer.content())
        .build();
  }

  public SopmodamAnswer toDomain() {
    return new SopmodamAnswer(id, questionId, memberId, content, getCreatedAt(), getUpdatedAt());
  }

  public void updateContent(String content) {
    this.content = content;
  }
}
