package com.devlogix.attachment.dto;

import java.time.LocalDateTime;

public class ImageAttachment {
    public Long id;
    public Long errorRecordId;
    public Long troubleshootingId;
    public String fileName;
    public String contentType;
    public Integer sizeBytes;
    public Integer sortOrder;
    public LocalDateTime createdAt;
}
