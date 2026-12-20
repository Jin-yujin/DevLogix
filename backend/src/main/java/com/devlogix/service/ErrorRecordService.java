
package com.devlogix.service;

import com.devlogix.dto.ErrorRecord;
import com.devlogix.dto.ErrorRequest;
import com.devlogix.mapper.ErrorRecordMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ErrorRecordService {

    private final ErrorRecordMapper errorRecordMapper;

    public ErrorRecordService(ErrorRecordMapper errorRecordMapper) {
        this.errorRecordMapper = errorRecordMapper;
    }

    // 1. 로그인한 사용자 ID 확인
    public Long resolveUserId(String email) {

        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "로그인이 필요합니다.");
        }

        Long userId = errorRecordMapper.findUserIdByEmail(email);

        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "사용자를 찾을 수 없습니다.");
        }

        return userId;
    }

    // 2. 에러 등록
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

    // 3. 에러 목록 조회, 검색 및 필터링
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
                userId, keyword, language, status);
    }

    // 4. 에러 상세 조회
    public ErrorRecord findById(Long id, Long userId) {

        ErrorRecord errorRecord =
                errorRecordMapper.findById(id, userId);

        if (errorRecord == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "에러 기록을 찾을 수 없습니다.");
        }

        return errorRecord;
    }

    // 5. 에러 수정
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

    // 6. 에러 삭제
    @Transactional
    public void delete(Long id, Long userId) {

        findById(id, userId);

        errorRecordMapper.delete(id, userId);
    }

    // 7. 해결 상태 변경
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

    // 8. 올바른 해결 상태인지 검증
    private void validateStatus(String status) {

        if (!"UNSOLVED".equals(status)
                && !"SOLVED".equals(status)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "해결 상태는 UNSOLVED 또는 SOLVED여야 합니다.");
        }
    }
}
