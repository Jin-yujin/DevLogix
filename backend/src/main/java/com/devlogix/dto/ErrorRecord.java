
package com.devlogix.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ErrorRecord {

    public Long id;
    public Long userId;
    public String title;
    public String language;
    public String framework;
    public String errorMessage;
    public String codeSnippet;
    public List<ErrorDetail> details = new ArrayList<>();
    public String status;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;

}
