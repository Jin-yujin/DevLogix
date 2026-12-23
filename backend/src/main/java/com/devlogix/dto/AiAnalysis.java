package com.devlogix.dto;

import java.time.LocalDateTime;

public class AiAnalysis {

    public Long id;
    public Long errorRecordId;

    public String rootCause;
    public String explanation;
    public String solution;
    public String suggestedCode;
    public String modelName;

    public LocalDateTime createdAt;
}