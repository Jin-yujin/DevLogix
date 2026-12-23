package com.devlogix.troubleshooting.service;

import com.devlogix.attachment.service.ImageAttachmentService;
import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;
import com.devlogix.troubleshooting.domain.Troubleshooting;
import com.devlogix.troubleshooting.dto.TroubleshootingRequest;
import com.devlogix.troubleshooting.mapper.TroubleshootingMapper;
import com.devlogix.troubleshooting.mapper.ImprovementAnalysisMapper;
import com.devlogix.troubleshooting.domain.TroubleshootingImprovementAnalysis;
import com.devlogix.troubleshooting.dto.ImprovementAnalysisRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TroubleshootingService {

    private final TroubleshootingMapper mapper;
    private final ImprovementAnalysisMapper analysisMapper;
    private final ImprovementAnalysisService improvementAnalysisService;
    private final ImageAttachmentService imageAttachmentService;
    private final Clock clock;

    @Transactional
    public Troubleshooting create(long userId, long errorId, TroubleshootingRequest body) {
        return create(userId, errorId, body, null);
    }

    @Transactional
    public Troubleshooting create(
            long userId,
            long errorId,
            TroubleshootingRequest body,
            List<MultipartFile> images
    ) {
        Troubleshooting item = new Troubleshooting();
        item.setErrorRecordId(errorId);
        var analysis = prepareAnalysis(userId, errorId, null, body);
        if (mapper.insert(userId, item, body) == 0) {
            throw new BusinessException(ErrorCode.ERROR_RECORD_NOT_FOUND);
        }
        saveAnalysis(userId, item.getId(), analysis);
        imageAttachmentService.replaceForTroubleshooting(userId, item.getId(), List.of(), images);
        return get(userId, item.getId());
    }

    public List<Troubleshooting> list(long userId, Long errorId, boolean favorites) {
        if (errorId != null && !mapper.ownsError(userId, errorId)) {
            throw new BusinessException(ErrorCode.ERROR_RECORD_NOT_FOUND);
        }
        List<Troubleshooting> records = mapper.list(userId, errorId, favorites);
        attachImages(userId, records);
        return records;
    }

    public Troubleshooting get(long userId, long id) {
        Troubleshooting record = mapper.find(userId, id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TROUBLESHOOTING_NOT_FOUND));
        record.setImages(imageAttachmentService.listForTroubleshootings(userId, List.of(id)));
        analysisMapper.findLatest(id, userId).ifPresent(saved ->
                record.setImprovementAnalysis(improvementAnalysisService.toResponse(record, userId, saved)));
        return record;
    }

    @Transactional
    public Troubleshooting update(long userId, long id, TroubleshootingRequest body) {
        var analysis = prepareAnalysis(userId, null, id, body);
        mapper.update(userId, id, body);
        saveAnalysis(userId, id, analysis);
        return get(userId, id);
    }

    @Transactional
    public Troubleshooting updateWithImages(
            long userId,
            long id,
            TroubleshootingRequest body,
            List<Long> keepImageIds,
            List<MultipartFile> images
    ) {
        var analysis = prepareAnalysis(userId, null, id, body);
        if (mapper.update(userId, id, body) == 0 && mapper.find(userId, id).isEmpty()) {
            throw new BusinessException(ErrorCode.TROUBLESHOOTING_NOT_FOUND);
        }
        saveAnalysis(userId, id, analysis);
        imageAttachmentService.replaceForTroubleshooting(userId, id, keepImageIds, images);
        return get(userId, id);
    }

    @Transactional
    public Troubleshooting favorite(long userId, long id, boolean state) {
        // 동일 값으로 갱신하면 변경 행 수가 0일 수 있으므로 소유자 조건으로 다시 조회한다.
        mapper.favorite(userId, id, state);
        return get(userId, id);
    }

    @Transactional
    public void delete(long userId, long id) {
        if (mapper.softDelete(userId, id, LocalDateTime.now(clock)) == 0) {
            throw new BusinessException(ErrorCode.TROUBLESHOOTING_NOT_FOUND);
        }
    }

    private void attachImages(long userId, List<Troubleshooting> records) {
        if (records.isEmpty()) return;
        var imageGroups = imageAttachmentService.listForTroubleshootings(
                        userId,
                        records.stream().map(Troubleshooting::getId).toList())
                .stream()
                .collect(java.util.stream.Collectors.groupingBy(image -> image.troubleshootingId));
        records.forEach(record ->
                record.setImages(imageGroups.getOrDefault(record.getId(), List.of())));
    }

    private TroubleshootingImprovementAnalysis prepareAnalysis(
            long userId,
            Long errorId,
            Long troubleshootingId,
            TroubleshootingRequest body
    ) {
        var response = body.improvementAnalysis();
        if (response == null) return null;
        Long linkedErrorId = errorId;
        if (linkedErrorId == null) {
            linkedErrorId = mapper.find(userId, troubleshootingId)
                    .map(Troubleshooting::getErrorRecordId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.TROUBLESHOOTING_NOT_FOUND));
        }
        return improvementAnalysisService.toStorage(linkedErrorId,
                userId, response, new ImprovementAnalysisRequest(body.originalCode(), body.improvedCode(),
                        body.resolutionNote(), body.improvementReason()));
    }

    private void saveAnalysis(long userId, long troubleshootingId, TroubleshootingImprovementAnalysis analysis) {
        if (analysis != null && analysisMapper.insert(troubleshootingId, userId, analysis) == 0) {
            throw new BusinessException(ErrorCode.TROUBLESHOOTING_NOT_FOUND);
        }
    }
}
