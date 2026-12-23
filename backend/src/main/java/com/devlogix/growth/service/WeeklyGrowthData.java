package com.devlogix.growth.service;

import com.devlogix.ai.AiInputSafety;
import com.devlogix.ai.AiEvidenceQuality;
import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;
import com.devlogix.growth.domain.WeeklyGrowthReport;
import com.devlogix.growth.dto.WeeklyGrowthAnalysis;
import com.devlogix.growth.dto.WeeklyGrowthAnalysis.PortfolioCandidate;
import com.devlogix.growth.dto.WeeklyGrowthResponse.AnalysisRestriction;
import com.devlogix.growth.dto.WeeklyGrowthStats;
import com.devlogix.growth.dto.WeeklyGrowthStats.TechnologyCount;
import com.devlogix.growth.dto.WeeklyGrowthStats.WeekComparison;
import com.devlogix.growth.mapper.WeeklyGrowthMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WeeklyGrowthData {
    private static final String DEFINITIONS = "한국 표준시 월요일 0시부터 다음 월요일 0시 전까지 집계합니다. "
            + "해결 전환은 같은 주의 에러당 한 번만 세며 V4 이전 시점은 추정하지 않습니다. "
            + "해결률은 신규 에러 중 현재 해결 상태인 비율입니다. "
            + "언어와 프레임워크는 신규 에러 기준 상위 8개입니다.";
    private static final Pattern CREDENTIALS = Pattern.compile(
            "(?i)authorization\\s*[:=]|://[^\\s/@]+:[^\\s/@]+@|(?:access[_-]?key|client[_-]?secret|credential)\\s*[:=]");
    // LanguageSelect의 표준 옵션과 같은 표기를 사용한다.
    private static final Map<String, String> STANDARD_LANGUAGES = List.of(
            "Java", "Kotlin", "JavaScript", "TypeScript", "Python", "C", "C++", "C#", "Go", "Rust",
            "Swift", "Dart", "PHP", "Ruby", "SQL", "HTML", "CSS", "Shell", "기타").stream()
            .collect(Collectors.toUnmodifiableMap(name -> name.toLowerCase(Locale.ROOT), Function.identity()));

    private final WeeklyGrowthMapper mapper;
    private final JsonMapper json;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public WeeklyGrowthStats statistics(long userId, LocalDate start) {
        return statisticsPair(userId, start).current();
    }

    private StatisticsPair statisticsPair(long userId, LocalDate start) {
        Counts current = counts(userId, start);
        Counts previous = counts(userId, start.minusWeeks(1));
        var languageRows = mapper.languages(userId, start.atStartOfDay(), start.plusWeeks(1).atStartOfDay());
        var frameworks = safeTechnologies(mapper.frameworks(userId, start.atStartOfDay(), start.plusWeeks(1).atStartOfDay()));
        return new StatisticsPair(statistics(start, current, previous, normalizedLanguages(languageRows), frameworks),
                statistics(start, current, previous, safeTechnologies(languageRows), frameworks));
    }

    private WeeklyGrowthStats statistics(LocalDate start, Counts current, Counts previous,
                                         List<TechnologyCount> languages, List<TechnologyCount> frameworks) {
        return new WeeklyGrowthStats(start, start.plusDays(6), "Asia/Seoul",
                current.newErrors, current.solved, current.solvedNew,
                current.newErrors - current.solvedNew,
                current.newErrors == 0 ? 0.0 : 100.0 * current.solvedNew / current.newErrors,
                current.troubleshootings, current.why, current.errorAnalyses, current.improvementAnalyses,
                languages, frameworks,
                new WeekComparison(current.newErrors - previous.newErrors, current.solved - previous.solved,
                        current.troubleshootings - previous.troubleshootings, current.why - previous.why,
                        previous.hasActivity()), DEFINITIONS);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Source load(long userId, LocalDate start) {
        Snapshot snapshot = snapshot(userId, start);
        WeeklyGrowthReport saved = mapper.find(userId, start);
        if (saved == null) return new Source(snapshot, null, null, false, null, List.of());

        JsonNode evidence = json.readTree(saved.getEvidenceSnapshot());
        boolean hasRecordKeys = evidence.path("version").asInt() == 2 && evidence.path("recordKeys").isArray();
        boolean stale = !(hasRecordKeys ? snapshot.hash() : snapshot.legacyHash()).equals(saved.getEvidenceHash());
        AnalysisRestriction restriction = null;
        if (hasRecordKeys) {
            for (JsonNode key : evidence.path("recordKeys")) {
                if (!key.isString() || !snapshot.recordKeys().contains(key.asString())) {
                    restriction = AnalysisRestriction.SOURCE_DELETED;
                    break;
                }
            }
        } else if (stale) {
            restriction = AnalysisRestriction.LEGACY_EVIDENCE;
        }

        WeeklyGrowthAnalysis analysis = json.readValue(saved.getReportContent(), WeeklyGrowthAnalysis.class);
        if (restriction == null) return new Source(snapshot, saved, analysis, stale, null, List.of());

        // 자유 형식 분석과 추천 사유는 삭제된 원본의 내용을 언급할 수 있다.
        // 추천 항목 중 접근 가능한 현재 DB 제목과 링크만 별도로 제공한다.
        List<PortfolioCandidate> candidates = analysis.portfolioCandidates().stream()
                .map(candidate -> new PortfolioCandidate(candidate.troubleshootingId(),
                        safeText(mapper.activeCandidateTitle(userId, candidate.troubleshootingId()), 120), null))
                .filter(candidate -> !candidate.title().isBlank())
                .toList();
        return new Source(snapshot, saved, null, true, restriction, candidates);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public void save(WeeklyGrowthReport report, WeeklyGrowthReport expected) {
        long userId = report.getUserId();
        LocalDate week = report.getWeekStart();
        if (mapper.lockOwner(userId) == null) throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        WeeklyGrowthReport current = mapper.find(userId, week);
        if (!sameReport(current, expected) || !snapshot(userId, week).hash().equals(report.getEvidenceHash())) {
            throw new BusinessException(ErrorCode.GROWTH_REPORT_CHANGED);
        }
        if (current == null) {
            mapper.insert(report);
        } else {
            mapper.update(report);
        }
    }

    private Snapshot snapshot(long userId, LocalDate week) {
        StatisticsPair stats = statisticsPair(userId, week);
        LocalDateTime start = week.atStartOfDay();
        LocalDateTime end = week.plusWeeks(1).atStartOfDay();
        var errorRows = mapper.errorEvidence(userId, start, end);
        var troubleshootingRows = mapper.troubleshootingEvidence(userId, start, end);
        var errors = errorRows.stream().map(row -> new ErrorEvidence(
                        evidenceText(row.title(), 120), standardLanguage(safeText(row.language(), 60)),
                        safeText(row.framework(), 60), row.status()))
                .filter(row -> !row.title().isBlank())
                .toList();
        var troubleshootings = troubleshootingRows.stream().map(row -> new TroubleshootingEvidence(
                        Long.toString(row.id()), evidenceText(row.title(), 120), evidenceText(row.errorTitle(), 120),
                        standardLanguage(safeText(row.language(), 60)), safeText(row.framework(), 60),
                        evidenceText(row.resolutionNote(), 350), evidenceText(row.improvementReason(), 400),
                        evidenceText(row.improvementEffect(), 220)))
                .filter(row -> !row.title().isBlank() && (!row.why().isBlank() || !row.resolution().isBlank()))
                .toList();
        Evidence evidence = new Evidence(errors, troubleshootings);
        Set<String> recordKeys = new LinkedHashSet<>();
        MessageDigest legacy = newDigest();
        legacy.update(json.writeValueAsBytes(List.of("weekly-growth-v1", stats.legacy(), errorRows, troubleshootingRows)));
        addRecordVersions(userId, start, end, recordKeys, legacy);
        String legacyHash = HexFormat.of().formatHex(legacy.digest());
        MessageDigest hash = newDigest();
        hash.update(json.writeValueAsBytes(List.of("weekly-growth-v2", legacyHash, stats.current(), evidence)));
        addRecordVersions(userId, start.minusWeeks(1), start, recordKeys, hash);
        return new Snapshot(stats.current(), json.writeValueAsString(evidence),
                json.writeValueAsString(new SavedEvidence(2, recordKeys, evidence)),
                HexFormat.of().formatHex(hash.digest()), legacyHash, recordKeys,
                errors.size() + troubleshootings.size(), troubleshootings);
    }

    private void addRecordVersions(long userId, LocalDateTime start, LocalDateTime end,
                                   Set<String> recordKeys, MessageDigest hash) {
        try (var versions = mapper.recordVersions(userId, start, end)) {
            for (String version : versions) {
                int idEnd = version.indexOf(':', version.indexOf(':') + 1);
                recordKeys.add(version.substring(0, idEnd));
                hash.update((version + "\n").getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new IllegalStateException("성장 리포트 근거를 확인할 수 없습니다.", e);
        }

    }

    private Counts counts(long userId, LocalDate week) {
        LocalDateTime start = week.atStartOfDay();
        LocalDateTime end = week.plusWeeks(1).atStartOfDay();
        var errors = mapper.newErrors(userId, start, end);
        var troubleshootings = mapper.newTroubleshootings(userId, start, end);
        return new Counts(errors.total(), errors.solved(), mapper.solvedDuringWeek(userId, start, end),
                troubleshootings.total(), troubleshootings.why(), mapper.errorAnalyses(userId, start, end),
                mapper.improvementAnalyses(userId, start, end));
    }

    private List<TechnologyCount> safeTechnologies(List<TechnologyCount> values) {
        return values.stream().filter(item -> !safeText(item.name(), 80).isEmpty()).limit(8).toList();
    }

    private List<TechnologyCount> normalizedLanguages(List<TechnologyCount> values) {
        Map<String, Long> totals = new HashMap<>();
        for (TechnologyCount item : values) {
            if (!safeText(item.name(), 80).isEmpty()) {
                totals.merge(standardLanguage(item.name().strip()), item.count(), Long::sum);
            }
        }
        return totals.entrySet().stream().map(entry -> new TechnologyCount(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparingLong(TechnologyCount::count).reversed().thenComparing(TechnologyCount::name))
                .limit(8)
                .toList();
    }

    private String standardLanguage(String value) {
        return STANDARD_LANGUAGES.getOrDefault(value.toLowerCase(Locale.ROOT), value);
    }

    static String safeText(String text, int maxLength) {
        if (text == null || text.isBlank() || CREDENTIALS.matcher(text).find()) return "";
        try {
            AiInputSafety.rejectSensitive(text);
        } catch (BusinessException e) {
            return "";
        }
        String trimmed = text.strip();
        int length = Math.min(trimmed.codePointCount(0, trimmed.length()), maxLength);
        return trimmed.substring(0, trimmed.offsetByCodePoints(0, length));
    }

    private String evidenceText(String text, int maxLength) {
        return AiEvidenceQuality.lacksExplanation(text) ? "" : safeText(text, maxLength);
    }

    private boolean sameReport(WeeklyGrowthReport current, WeeklyGrowthReport expected) {
        if (current == null || expected == null) return current == expected;
        return current.getId().equals(expected.getId())
                && current.getGeneratedAt().equals(expected.getGeneratedAt())
                && current.getEvidenceHash().equals(expected.getEvidenceHash())
                && current.getReportContent().equals(expected.getReportContent())
                && Objects.equals(current.getModelName(), expected.getModelName());
    }

    private MessageDigest newDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("성장 리포트 근거 해시를 계산할 수 없습니다.", e);
        }
    }

    private record Counts(long newErrors, long solvedNew, long solved, long troubleshootings,
                          long why, long errorAnalyses, long improvementAnalyses) {
        boolean hasActivity() {
            return newErrors + solved + troubleshootings + errorAnalyses + improvementAnalyses > 0;
        }
    }

    private record StatisticsPair(WeeklyGrowthStats current, WeeklyGrowthStats legacy) {}

    record Source(Snapshot snapshot, WeeklyGrowthReport saved, WeeklyGrowthAnalysis analysis, boolean stale,
                  AnalysisRestriction restriction, List<PortfolioCandidate> availableCandidates) {}

    record Snapshot(WeeklyGrowthStats statistics, String evidence, String savedEvidence, String hash, String legacyHash,
                    Set<String> recordKeys, int evidenceCount,
                    List<TroubleshootingEvidence> troubleshootings) {
        boolean insufficientData() {
            return evidenceCount < 2;
        }
    }

    private record Evidence(List<ErrorEvidence> errors, List<TroubleshootingEvidence> troubleshootings) {}

    private record SavedEvidence(int version, Set<String> recordKeys, Evidence evidence) {}

    private record ErrorEvidence(String title, String language, String framework, String status) {}

    record TroubleshootingEvidence(String id, String title, String errorTitle, String language,
                                   String framework, String resolution, String why, String observedEffect) {}
}
