
package com.devlogix.dto;

import java.time.LocalDateTime;

public class ErrorRecord {

    public Long id;
    public Long userId;
    public String title;
    public String language;
    public String framework;
    public String errorMessage;
    public String codeSnippet;
    public String status;
    public LocalDateTime createdAt;
    public LocalDateTime updatedAt;

}
