package com.devlogix.troubleshooting.service;

import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;
import com.devlogix.troubleshooting.domain.Troubleshooting;
import com.devlogix.troubleshooting.dto.TroubleshootingRequest;
import com.devlogix.troubleshooting.mapper.TroubleshootingMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TroubleshootingService {

    private final TroubleshootingMapper mapper;

    @Transactional
    public Troubleshooting create(long userId, long errorId, TroubleshootingRequest body) {
        Troubleshooting item = new Troubleshooting();
        item.setErrorRecordId(errorId);
        if (mapper.insert(userId, item, body) == 0) {
            throw new BusinessException(ErrorCode.ERROR_RECORD_NOT_FOUND);
        }
        return get(userId, item.getId());
    }

    public List<Troubleshooting> list(long userId, Long errorId, boolean favorites) {
        if (errorId != null && !mapper.ownsError(userId, errorId)) {
            throw new BusinessException(ErrorCode.ERROR_RECORD_NOT_FOUND);
        }
        return mapper.list(userId, errorId, favorites);
    }

    public Troubleshooting get(long userId, long id) {
        return mapper.find(userId, id)
                .orElseThrow(() -> new BusinessException(ErrorCode.TROUBLESHOOTING_NOT_FOUND));
    }

    @Transactional
    public Troubleshooting update(long userId, long id, TroubleshootingRequest body) {
        mapper.update(userId, id, body);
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
        if (mapper.delete(userId, id) == 0) {
            throw new BusinessException(ErrorCode.TROUBLESHOOTING_NOT_FOUND);
        }
    }
}
