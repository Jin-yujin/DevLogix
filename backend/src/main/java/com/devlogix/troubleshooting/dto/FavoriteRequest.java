package com.devlogix.troubleshooting.dto;

import jakarta.validation.constraints.AssertTrue;
import tools.jackson.databind.JsonNode;

public record FavoriteRequest(JsonNode isFavorite) {

    @AssertTrue(message = "즐겨찾기 여부는 true 또는 false로 입력해 주세요.")
    public boolean isValidState() {
        return isFavorite != null && isFavorite.isBoolean();
    }
}
