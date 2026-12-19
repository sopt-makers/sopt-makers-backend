package org.sopt.makers.api.controller.crew.soptmap.dto;

import jakarta.validation.constraints.*;
import java.util.List;
import org.sopt.makers.domain.crew.soptmap.*;

public record SoptMapBodyRequest(
    @NotBlank @Size(max = 30) String placeName,
    @Size(max = 80) String description,
    @NotNull @Size(min = 1, max = 1) List<@NotNull MapTag> tags,
    @Size(max = 255) String naverLink,
    @Size(max = 500) String kakaoLink,
    @Size(max = 80) String goodPoint,
    @Size(max = 80) String badPoint,
    @Min(1) Integer capacity,
    @PositiveOrZero Long totalPrice,
    @Min(1) Integer nights,
    @Size(max = 1000) String reservationLink,
    @NotBlank @Size(max = 255) String roadAddress,
    @Size(max = 100) String detailAddress,
    @Size(max = 100) String kakaoPlaceName) {
  public SoptMap.Values toValues() {
    boolean stay = tags.contains(MapTag.ACCOMMODATION);
    return new SoptMap.Values(
        placeName,
        stay ? null : description,
        tags,
        naverLink,
        kakaoLink,
        new SoptMap.Details(
            stay ? goodPoint : null,
            stay ? badPoint : null,
            stay ? capacity : null,
            stay ? totalPrice : null,
            stay ? nights : null,
            stay ? reservationLink : null,
            roadAddress.strip(),
            detailAddress,
            kakaoPlaceName,
            null,
            null));
  }
}
