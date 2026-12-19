package org.sopt.makers.api.controller.crew.admin.mumu.dto;

import java.time.LocalDateTime;
import org.sopt.makers.domain.crew.mumu.MumuText;

public record AdminMumuTextResponse(
    Long id,
    String text,
    String category,
    LocalDateTime showStartDate,
    LocalDateTime showEndDate,
    MumuTextStatus status) {

  public static AdminMumuTextResponse from(MumuText mumuText, LocalDateTime now) {
    return new AdminMumuTextResponse(
        mumuText.id(),
        mumuText.text(),
        mumuText.category(),
        mumuText.showStartDate(),
        mumuText.showEndDate(),
        MumuTextStatus.from(now, mumuText.showStartDate(), mumuText.showEndDate()));
  }
}
