package org.sopt.makers.api.controller.crew.admin.mumu;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.sopt.makers.api.controller.crew.admin.mumu.dto.AdminMumuTextResponse;
import org.sopt.makers.api.controller.crew.admin.mumu.dto.MumuTextUpsertRequest;
import org.sopt.makers.core.response.BaseResponse;
import org.springframework.http.ResponseEntity;

@Tag(name = "어드민 CREW 무무 텍스트", description = "CREW 무무 텍스트 관리 API")
public interface AdminMumuTextApi {

  @Operation(summary = "무무 텍스트 목록 조회")
  ResponseEntity<BaseResponse<List<AdminMumuTextResponse>>> getMumuTexts();

  @Operation(summary = "무무 텍스트 생성")
  ResponseEntity<BaseResponse<AdminMumuTextResponse>> createMumuText(MumuTextUpsertRequest request);

  @Operation(summary = "무무 텍스트 수정")
  ResponseEntity<BaseResponse<AdminMumuTextResponse>> updateMumuText(
      Long mumuTextId, MumuTextUpsertRequest request);

  @Operation(summary = "무무 텍스트 삭제")
  ResponseEntity<BaseResponse<Void>> deleteMumuText(Long mumuTextId);
}
