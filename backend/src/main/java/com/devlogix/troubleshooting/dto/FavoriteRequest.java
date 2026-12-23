package com.devlogix.troubleshooting.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import tools.jackson.databind.JsonNode;

public record FavoriteRequest(
        @Schema(description = "true 등록, false 해제", implementation = Boolean.class,
                requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
        JsonNode isFavorite
) {

    @Schema(hidden = true)
    @AssertTrue(message = "즐겨찾기 여부는 true 또는 false로 입력해 주세요.")
    public boolean isValidState() {
        return isFavorite != null && isFavorite.isBoolean();
    }
}
