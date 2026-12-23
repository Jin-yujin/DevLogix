package com.devlogix.attachment.dto;

public class ImageContent {
    public Long id;
    public Long userId;
    public Long errorRecordId;
    public Long troubleshootingId;
    public String fileName;
    public String contentType;
    public Integer sizeBytes;
    public Integer sortOrder;
    public byte[] imageData;
}
