
package com.devlogix.service;

import com.devlogix.dto.ErrorRecord;
import com.devlogix.dto.ErrorRequest;
import com.devlogix.mapper.ErrorRecordMapper;
import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ErrorRecordService {

    private final ErrorRecordMapper errorRecordMapper;

    public ErrorRecordService(ErrorRecordMapper errorRecordMapper) {
        this.errorRecordMapper = errorRecordMapper;
    }

    // 에러 등록
    @Transactional
    public ErrorRecord create(Long userId, ErrorRequest request) {

        ErrorRecord errorRecord = new ErrorRecord();

        errorRecord.userId = userId;
        errorRecord.title = request.title();
        errorRecord.language = request.language();
        errorRecord.framework = request.framework();
        errorRecord.errorMessage = request.errorMessage();
        errorRecord.codeSnippet = request.codeSnippet();

        errorRecordMapper.insert(errorRecord);

        return findById(errorRecord.id, userId);
    }

    // 에러 목록 조회, 검색 및 필터링
    public List<ErrorRecord> findAll(
            Long userId,
            String keyword,
            String language,
            String status
    ) {

        if (status != null && !status.isBlank()) {
            validateStatus(status);
        }

        return errorRecordMapper.findAll(
                userId, keyword, language, status == null || status.isBlank() ? null : status);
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

        return errorRecord;
    }

    // 에러 수정
    @Transactional
    public ErrorRecord update(
            Long id,
            Long userId,
            ErrorRequest request
    ) {

        ErrorRecord errorRecord = findById(id, userId);

        errorRecord.title = request.title();
        errorRecord.language = request.language();
        errorRecord.framework = request.framework();
        errorRecord.errorMessage = request.errorMessage();
        errorRecord.codeSnippet = request.codeSnippet();

        errorRecordMapper.update(errorRecord);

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
}
