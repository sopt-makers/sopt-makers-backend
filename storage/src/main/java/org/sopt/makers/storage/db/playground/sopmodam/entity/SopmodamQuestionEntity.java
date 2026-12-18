package org.sopt.makers.storage.db.playground.sopmodam.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import org.sopt.makers.domain.playground.sopmodam.SopmodamQuestion;
import org.sopt.makers.storage.db.common.BaseEntity;

@Entity
@Table(name = "sopmodam_question")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder(access = AccessLevel.PRIVATE)
public class SopmodamQuestionEntity extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private Long roundId;

  @Column(nullable = false)
  private String content;

  @Column(nullable = false)
  private boolean isSelected;

  @Column(nullable = false)
  private int voteCount;

  public static SopmodamQuestionEntity from(SopmodamQuestion question) {
    return SopmodamQuestionEntity.builder()
        .id(question.id())
        .roundId(question.roundId())
        .content(question.content())
        .isSelected(question.isSelected())
        .voteCount(question.voteCount())
        .build();
  }

  public SopmodamQuestion toDomain() {
    return new SopmodamQuestion(id, roundId, content, isSelected, voteCount);
  }

  public void updateContent(String content) {
    this.content = content;
  }
}
