package com.devlogix.troubleshooting.service;

import com.devlogix.troubleshooting.dto.ImprovementAnalysisSnapshot;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class ImprovementAnalysisSnapshotHasher {
    private ImprovementAnalysisSnapshotHasher() {}

    public static String hash(ImprovementAnalysisSnapshot snapshot, JsonMapper mapper) {
        try {
            byte[] content = mapper.writeValueAsString(snapshot).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (tools.jackson.core.JacksonException | NoSuchAlgorithmException e) {
            throw new IllegalStateException("개선 분석 입력 스냅샷 해시를 계산할 수 없습니다.", e);
        }
    }
}
