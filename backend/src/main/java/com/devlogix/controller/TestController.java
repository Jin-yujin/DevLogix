package com.devlogix.controller;

import com.devlogix.mapper.TestMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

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
}