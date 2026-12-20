package com.devlogix.controller;

import com.devlogix.dto.AiAnalysis;
import com.devlogix.service.AiAnalysisService;
import com.devlogix.service.ErrorRecordService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/errors")
public class AiAnalysisController {

    private final AiAnalysisService aiAnalysisService;
    private final ErrorRecordService errorRecordService;

    public AiAnalysisController(
            AiAnalysisService aiAnalysisService,
            ErrorRecordService errorRecordService) {

        this.aiAnalysisService = aiAnalysisService;
        this.errorRecordService = errorRecordService;
    }


    // 1. AI 에러 분석 및 재분석
    @PostMapping("/{id}/analyze")
    @ResponseStatus(HttpStatus.CREATED)
    public AiAnalysis analyze(
            @PathVariable("id") Long id,
            Principal principal) {

        Long userId = getUserId(principal);

        return aiAnalysisService.analyze(id, userId);
    }


    // 2. AI 분석 이력 조회
    @GetMapping("/{id}/analyses")
    public List<AiAnalysis> findAll(
            @PathVariable("id") Long id,
            Principal principal) {

        Long userId = getUserId(principal);

        return aiAnalysisService.findAll(id, userId);
    }


    private Long getUserId(Principal principal) {

        if (principal == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "로그인이 필요합니다."
            );
        }

        return errorRecordService.resolveUserId(
                principal.getName());
    }
}