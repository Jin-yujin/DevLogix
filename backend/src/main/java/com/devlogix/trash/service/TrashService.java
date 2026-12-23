package com.devlogix.trash.service;

import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;
import com.devlogix.trash.dto.TrashEntry;
import com.devlogix.trash.dto.TrashEntry.LinkedTroubleshooting;
import com.devlogix.trash.mapper.TrashMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TrashService {
    private static final long RETENTION_DAYS = 7;

    private final TrashMapper mapper;
    private final Clock clock;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<TrashEntry> list(long userId) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<TrashEntry> entries = new ArrayList<>();
        entries.addAll(mapper.listDeletedErrors(userId));
        entries.addAll(mapper.listDeletedTroubleshootings(userId));
        var linked = mapper.listLinkedToDeletedErrors(userId).stream()
                .collect(Collectors.groupingBy(TrashMapper.LinkedRow::parentId));
        return entries.stream()
                .map(entry -> withExpiry(entry, now, "ERROR".equals(entry.recordType())
                        ? linked.getOrDefault(entry.id(), List.of()) : List.of()))
                .sorted(Comparator.comparing(TrashEntry::deletedAt).reversed()
                        .thenComparing(TrashEntry::recordType)
                        .thenComparingLong(TrashEntry::id))
                .toList();
    }

    @Transactional
    public void restore(long userId, String recordType, long id) {
        int changed = switch (recordType) {
            case "ERROR" -> mapper.restoreError(id, userId);
            case "TROUBLESHOOTING" -> {
                requireActiveParent(userId, id);
                yield mapper.restoreTroubleshooting(id, userId);
            }
            default -> throw new BusinessException(ErrorCode.INVALID_INPUT);
        };
        if (changed == 0) throw notFound(recordType);
    }

    @Transactional
    public void permanentlyDelete(long userId, String recordType, long id) {
        int changed = switch (recordType) {
            case "ERROR" -> mapper.permanentlyDeleteError(id, userId);
            case "TROUBLESHOOTING" -> {
                requireActiveParent(userId, id);
                yield mapper.permanentlyDeleteTroubleshooting(id, userId);
            }
            default -> throw new BusinessException(ErrorCode.INVALID_INPUT);
        };
        if (changed == 0) throw notFound(recordType);
    }

    @Transactional
    public int purgeExpired() {
        LocalDateTime cutoff = LocalDateTime.now(clock).minusDays(RETENTION_DAYS);
        int errors = mapper.purgeExpiredErrors(cutoff);
        int troubleshootings = mapper.purgeExpiredTroubleshootings(cutoff);
        return troubleshootings + errors;
    }

    private void requireActiveParent(long userId, long id) {
        if (mapper.lockActiveParent(id, userId) == null) {
            throw new BusinessException(ErrorCode.TROUBLESHOOTING_NOT_FOUND);
        }
    }

    private TrashEntry withExpiry(TrashEntry entry, LocalDateTime now, List<TrashMapper.LinkedRow> linked) {
        LocalDateTime expiresAt = entry.deletedAt().plusDays(RETENTION_DAYS);
        var children = linked.stream().map(row -> {
            LocalDateTime movedAt = row.deletedAt();
            LocalDateTime deletedAt = movedAt != null && movedAt.isBefore(entry.deletedAt()) ? movedAt : entry.deletedAt();
            LocalDateTime childExpiry = deletedAt.plusDays(RETENTION_DAYS);
            return new LinkedTroubleshooting(row.id(), row.title(), movedAt != null,
                    deletedAt, childExpiry, remainingDays(now, childExpiry));
        }).toList();
        return new TrashEntry(
                entry.recordType(),
                entry.id(),
                entry.title(),
                entry.deletedAt(),
                expiresAt,
                remainingDays(now, expiresAt),
                children);
    }

    private long remainingDays(LocalDateTime now, LocalDateTime expiresAt) {
        long secondsRemaining = Duration.between(now, expiresAt).getSeconds();
        return secondsRemaining <= 0 ? 0 : (secondsRemaining + 86_399) / 86_400;
    }

    private BusinessException notFound(String recordType) {
        return switch (recordType) {
            case "ERROR" -> new BusinessException(ErrorCode.ERROR_RECORD_NOT_FOUND);
            case "TROUBLESHOOTING" -> new BusinessException(ErrorCode.TROUBLESHOOTING_NOT_FOUND);
            default -> new BusinessException(ErrorCode.INVALID_INPUT);
        };
    }
}
