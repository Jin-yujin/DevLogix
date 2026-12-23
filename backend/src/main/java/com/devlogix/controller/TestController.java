package com.devlogix.controller;

import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;
import com.devlogix.common.response.ApiResponse;
import com.devlogix.mapper.TestMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@org.springframework.context.annotation.Profile("(dev | test) & !prod")
@RestController
public class TestController {

    private final TestMapper testMapper;

    public TestController(TestMapper testMapper) {
        this.testMapper = testMapper;
    }

    @GetMapping("/api/test")
    public String test() {
        return "DB Connection Success! Users: "
                + testMapper.countUsers();
    }

    @GetMapping("/api/test/response")
    public ApiResponse<String> testResponse() {
        return ApiResponse.success("공통 응답 테스트 성공", "DevLogix");
    }

    @GetMapping("/api/test/exception")
    public ApiResponse<Void> testException() {
        throw new BusinessException(ErrorCode.NOT_FOUND);
    }
}
