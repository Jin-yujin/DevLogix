
package com.devlogix.service;

import com.devlogix.attachment.service.ImageAttachmentService;
import com.devlogix.dto.ErrorRecord;
import com.devlogix.dto.ErrorDetail;
import com.devlogix.dto.ErrorDetailRequest;
import com.devlogix.dto.ErrorRequest;
import com.devlogix.mapper.ErrorDetailMapper;
import com.devlogix.mapper.ErrorRecordMapper;
import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ErrorRecordService {

    private final ErrorRecordMapper errorRecordMapper;
    private final ErrorDetailMapper errorDetailMapper;
    private final ImageAttachmentService imageAttachmentService;
    private final Clock clock;

    public ErrorRecordService(
            ErrorRecordMapper errorRecordMapper,
            ErrorDetailMapper errorDetailMapper,
            ImageAttachmentService imageAttachmentService,
            Clock clock
    ) {
        this.errorRecordMapper = errorRecordMapper;
        this.errorDetailMapper = errorDetailMapper;
        this.imageAttachmentService = imageAttachmentService;
        this.clock = clock;
    }

    // 에러 등록
    @Transactional
    public ErrorRecord create(Long userId, ErrorRequest request) {
        return create(userId, request, null);
    }

    @Transactional
    public ErrorRecord create(Long userId, ErrorRequest request, List<MultipartFile> images) {
        List<ErrorDetail> details = details(request);
        ErrorRecord errorRecord = record(userId, request, details);
        errorRecordMapper.insert(errorRecord);
        errorDetailMapper.insertAll(errorRecord.id, details);
        imageAttachmentService.replaceForError(userId, errorRecord.id, List.of(), images);

        return findById(errorRecord.id, userId);
    }

    // 에러 목록 조회, 검색 및 필터링
    public List<ErrorRecord> findAll(
            Long userId,
            String keyword,
            String language,
            String status,
            String languageExact
    ) {
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        if (normalizedKeyword != null && normalizedKeyword.isEmpty()) {
            normalizedKeyword = null;
        }
        String normalizedLanguage = language == null ? null : language.trim();
        if (normalizedLanguage != null && normalizedLanguage.isEmpty()) {
            normalizedLanguage = null;
        }
        String normalizedExactLanguage = languageExact == null ? null : languageExact.trim();
        if (normalizedExactLanguage != null && normalizedExactLanguage.isEmpty()) {
            normalizedExactLanguage = null;
        }

        if (status != null && !status.isBlank()) {
            validateStatus(status);
        }

        List<ErrorRecord> records = errorRecordMapper.findAll(
                userId,
                normalizedKeyword,
                normalizedLanguage,
                status == null || status.isBlank() ? null : status,
                normalizedExactLanguage);
        attachDetails(records);
        return records;
    }

    // 에러 상세 조회
    public ErrorRecord findById(Long id, Long userId) {

        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        ErrorRecord errorRecord =
                errorRecordMapper.findById(id, userId);

        if (errorRecord == null) {
            throw new BusinessException(ErrorCode.ERROR_RECORD_NOT_FOUND);
        }

        errorRecord.details = errorDetailMapper.findByErrorRecordId(id);
        syncLegacyFields(errorRecord);
        errorRecord.images = imageAttachmentService.listForErrors(userId, List.of(id));
        return errorRecord;
    }

    // 에러 수정
    @Transactional
    public ErrorRecord update(
            Long id,
            Long userId,
            ErrorRequest request
    ) {
        return updateRecord(id, userId, request, null, null, false);
    }

    @Transactional
    public ErrorRecord updateWithImages(
            Long id,
            Long userId,
            ErrorRequest request,
            List<Long> keepImageIds,
            List<MultipartFile> images
    ) {
        return updateRecord(id, userId, request, keepImageIds, images, true);
    }

    private ErrorRecord updateRecord(
            Long id,
            Long userId,
            ErrorRequest request,
            List<Long> keepImageIds,
            List<MultipartFile> images,
            boolean replaceImages
    ) {
        findById(id, userId);
        List<ErrorDetail> details = details(request);
        ErrorRecord errorRecord = record(userId, request, details);
        errorRecord.id = id;
        errorRecordMapper.update(errorRecord);
        errorDetailMapper.deleteByErrorRecordId(id);
        errorDetailMapper.insertAll(id, details);
        if (replaceImages) {
            imageAttachmentService.replaceForError(userId, id, keepImageIds, images);
        }

        return findById(id, userId);
    }

    // 에러 삭제
    @Transactional
    public void delete(Long id, Long userId) {

        findById(id, userId);

        if (errorRecordMapper.softDelete(id, userId, LocalDateTime.now(clock)) == 0) {
            throw new BusinessException(ErrorCode.ERROR_RECORD_NOT_FOUND);
        }
    }

    // 해결 상태 변경
    @Transactional
    public ErrorRecord updateStatus(
            Long id,
            Long userId,
            String status
    ) {

        validateStatus(status);

        String currentStatus = errorRecordMapper.findStatusForUpdate(id, userId);
        if (currentStatus == null) {
            throw new BusinessException(ErrorCode.ERROR_RECORD_NOT_FOUND);
        }
        if (!currentStatus.equals(status)) {
            errorRecordMapper.updateStatus(id, userId, status);
            errorRecordMapper.insertStatusHistory(id, userId, status, LocalDateTime.now(clock));
        }

        return findById(id, userId);
    }

    // 올바른 해결 상태인지 검증
    private void validateStatus(String status) {

        if (!"UNSOLVED".equals(status)
                && !"SOLVED".equals(status)) {

            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    private ErrorRecord record(Long userId, ErrorRequest request, List<ErrorDetail> details) {
        ErrorRecord errorRecord = new ErrorRecord();
        errorRecord.userId = userId;
        errorRecord.title = request.title();
        errorRecord.language = request.language();
        errorRecord.framework = request.framework();
        errorRecord.otherMemo = request.otherMemo();
        errorRecord.details = details;
        syncLegacyFields(errorRecord);
        return errorRecord;
    }

    private List<ErrorDetail> details(ErrorRequest request) {
        List<ErrorDetailRequest> requested = request.normalizedDetails();
        List<ErrorDetail> result = new ArrayList<>(requested.size());
        for (int index = 0; index < requested.size(); index++) {
            ErrorDetailRequest source = requested.get(index);
            ErrorDetail detail = new ErrorDetail();
            detail.filePath = blankToNull(source.filePath());
            detail.errorMessage = source.errorMessage();
            detail.codeSnippet = blankToNull(source.codeSnippet());
            detail.sortOrder = index;
            result.add(detail);
        }
        return result;
    }

    private void attachDetails(List<ErrorRecord> records) {
        if (records.isEmpty()) return;

        List<Long> ids = records.stream().map(record -> record.id).toList();
        Map<Long, List<ErrorDetail>> detailsByRecord =
                errorDetailMapper.findByErrorRecordIds(ids).stream()
                        .collect(Collectors.groupingBy(detail -> detail.errorRecordId));
        records.forEach(record -> {
            record.details = detailsByRecord.getOrDefault(record.id, List.of());
            syncLegacyFields(record);
        });
        Map<Long, List<com.devlogix.attachment.dto.ImageAttachment>> imagesByRecord =
                imageAttachmentService.listForErrors(
                                records.get(0).userId,
                                ids)
                        .stream()
                        .collect(Collectors.groupingBy(image -> image.errorRecordId));
        records.forEach(record ->
                record.images = imagesByRecord.getOrDefault(record.id, List.of()));
    }

    private void syncLegacyFields(ErrorRecord record) {
        if (record.details == null || record.details.isEmpty()) return;
        ErrorDetail first = record.details.get(0);
        record.errorMessage = first.errorMessage;
        record.codeSnippet = first.codeSnippet;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
