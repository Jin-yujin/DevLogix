
package com.devlogix.service;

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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ErrorRecordService {

    private final ErrorRecordMapper errorRecordMapper;
    private final ErrorDetailMapper errorDetailMapper;

    public ErrorRecordService(
            ErrorRecordMapper errorRecordMapper,
            ErrorDetailMapper errorDetailMapper
    ) {
        this.errorRecordMapper = errorRecordMapper;
        this.errorDetailMapper = errorDetailMapper;
    }

    // 에러 등록
    @Transactional
    public ErrorRecord create(Long userId, ErrorRequest request) {
        List<ErrorDetail> details = details(request);
        ErrorRecord errorRecord = record(userId, request, details);
        errorRecordMapper.insert(errorRecord);
        errorDetailMapper.insertAll(errorRecord.id, details);

        return findById(errorRecord.id, userId);
    }

    // 에러 목록 조회, 검색 및 필터링
    public List<ErrorRecord> findAll(
            Long userId,
            String keyword,
            String language,
            String status
    ) {
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        if (normalizedKeyword != null && normalizedKeyword.isEmpty()) {
            normalizedKeyword = null;
        }
        String normalizedLanguage = language == null ? null : language.trim();
        if (normalizedLanguage != null && normalizedLanguage.isEmpty()) {
            normalizedLanguage = null;
        }

        if (status != null && !status.isBlank()) {
            validateStatus(status);
        }

        List<ErrorRecord> records = errorRecordMapper.findAll(
                userId, normalizedKeyword, normalizedLanguage, status == null || status.isBlank() ? null : status);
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
        return errorRecord;
    }

    // 에러 수정
    @Transactional
    public ErrorRecord update(
            Long id,
            Long userId,
            ErrorRequest request
    ) {

        findById(id, userId);
        List<ErrorDetail> details = details(request);
        ErrorRecord errorRecord = record(userId, request, details);
        errorRecord.id = id;
        errorRecordMapper.update(errorRecord);
        errorDetailMapper.deleteByErrorRecordId(id);
        errorDetailMapper.insertAll(id, details);

        return findById(id, userId);
    }

    // 에러 삭제
    @Transactional
    public void delete(Long id, Long userId) {

        findById(id, userId);

        if (errorRecordMapper.delete(id, userId) == 0) {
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

        findById(id, userId);

        errorRecordMapper.updateStatus(id, userId, status);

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
