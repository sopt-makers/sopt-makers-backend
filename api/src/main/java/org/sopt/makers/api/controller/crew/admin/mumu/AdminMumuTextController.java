package org.sopt.makers.api.controller.crew.admin.mumu;

import static org.sopt.makers.api.controller.crew.admin.mumu.AdminMumuTextSuccessCode.CREATE_MUMU_TEXT;
import static org.sopt.makers.api.controller.crew.admin.mumu.AdminMumuTextSuccessCode.DELETE_MUMU_TEXT;
import static org.sopt.makers.api.controller.crew.admin.mumu.AdminMumuTextSuccessCode.GET_MUMU_TEXTS;
import static org.sopt.makers.api.controller.crew.admin.mumu.AdminMumuTextSuccessCode.UPDATE_MUMU_TEXT;

import jakarta.validation.Valid;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.makers.api.common.factory.ResponseFactory;
import org.sopt.makers.api.controller.crew.admin.mumu.dto.AdminMumuTextResponse;
import org.sopt.makers.api.controller.crew.admin.mumu.dto.MumuTextUpsertRequest;
import org.sopt.makers.core.response.BaseResponse;
import org.sopt.makers.domain.crew.mumu.MumuText;
import org.sopt.makers.domain.crew.mumu.service.MumuTextService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/crew/mumu-text")
@RequiredArgsConstructor
public class AdminMumuTextController implements AdminMumuTextApi {

  private final MumuTextService mumuTextService;
  private final Clock clock;

  @Override
  @GetMapping
  public ResponseEntity<BaseResponse<List<AdminMumuTextResponse>>> getMumuTexts() {
    LocalDateTime now = LocalDateTime.now(clock);
    return ResponseFactory.typedSuccess(
        GET_MUMU_TEXTS,
        mumuTextService.findAll().stream()
            .map(text -> AdminMumuTextResponse.from(text, now))
            .toList());
  }

  @Override
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ResponseEntity<BaseResponse<AdminMumuTextResponse>> createMumuText(
      @Valid @RequestBody MumuTextUpsertRequest request) {
    MumuText text = mumuTextService.create(request.toCommand());
    return ResponseFactory.typedSuccess(
        CREATE_MUMU_TEXT, AdminMumuTextResponse.from(text, LocalDateTime.now(clock)));
  }

  @Override
  @PatchMapping("/{mumuTextId}")
  public ResponseEntity<BaseResponse<AdminMumuTextResponse>> updateMumuText(
      @PathVariable Long mumuTextId, @Valid @RequestBody MumuTextUpsertRequest request) {
    MumuText text = mumuTextService.update(mumuTextId, request.toCommand());
    return ResponseFactory.typedSuccess(
        UPDATE_MUMU_TEXT, AdminMumuTextResponse.from(text, LocalDateTime.now(clock)));
  }

  @Override
  @DeleteMapping("/{mumuTextId}")
  public ResponseEntity<BaseResponse<Void>> deleteMumuText(@PathVariable Long mumuTextId) {
    mumuTextService.delete(mumuTextId);
    return ResponseFactory.typedSuccess(DELETE_MUMU_TEXT);
  }
}
