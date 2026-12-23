package com.devlogix.attachment.service;

import com.devlogix.attachment.dto.ImageAttachment;
import com.devlogix.attachment.dto.ImageContent;
import com.devlogix.attachment.mapper.ImageAttachmentMapper;
import com.devlogix.common.exception.BusinessException;
import com.devlogix.common.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ImageAttachmentService {
    public static final int MAX_IMAGES = 5;
    public static final int MAX_IMAGE_BYTES = 5 * 1024 * 1024;
    private static final long MAX_IMAGE_PIXELS = 25_000_000L;

    private final ImageAttachmentMapper mapper;

    public ImageAttachmentService(ImageAttachmentMapper mapper) {
        this.mapper = mapper;
    }

    public List<ImageAttachment> listForErrors(long userId, List<Long> recordIds) {
        return recordIds.isEmpty() ? List.of() : mapper.listForErrors(userId, recordIds);
    }

    public List<ImageAttachment> listForTroubleshootings(long userId, List<Long> recordIds) {
        return recordIds.isEmpty() ? List.of() : mapper.listForTroubleshootings(userId, recordIds);
    }

    public ImageContent getContent(long userId, long imageId) {
        ImageContent image = mapper.findContentForUser(imageId, userId);
        if (image == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return image;
    }

    public void replaceForError(
            long userId,
            long recordId,
            List<Long> keepImageIds,
            List<MultipartFile> uploads
    ) {
        replace(userId, recordId, keepImageIds, uploads, true);
    }

    public void replaceForTroubleshooting(
            long userId,
            long recordId,
            List<Long> keepImageIds,
            List<MultipartFile> uploads
    ) {
        replace(userId, recordId, keepImageIds, uploads, false);
    }

    private void replace(
            long userId,
            long recordId,
            List<Long> requestedKeepIds,
            List<MultipartFile> uploads,
            boolean errorRecord
    ) {
        List<Long> keepIds = requestedKeepIds == null ? List.of() : List.copyOf(requestedKeepIds);
        List<MultipartFile> files = uploads == null ? List.of() : uploads;
        if (keepIds.size() + files.size() > MAX_IMAGES
                || new HashSet<>(keepIds).size() != keepIds.size()
                || keepIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        int ownedKeepCount = keepIds.isEmpty() ? 0
                : errorRecord
                ? mapper.countKeptErrorImages(userId, recordId, keepIds)
                : mapper.countKeptTroubleshootingImages(userId, recordId, keepIds);
        if (ownedKeepCount != keepIds.size()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        List<ValidatedImage> validated = new ArrayList<>(files.size());
        for (MultipartFile file : files) {
            validated.add(validate(file));
        }

        if (errorRecord) {
            mapper.deleteUnkeptErrorImages(userId, recordId, keepIds);
            for (int i = 0; i < keepIds.size(); i++) {
                mapper.orderErrorImage(userId, recordId, keepIds.get(i), i);
            }
        } else {
            mapper.deleteUnkeptTroubleshootingImages(userId, recordId, keepIds);
            for (int i = 0; i < keepIds.size(); i++) {
                mapper.orderTroubleshootingImage(userId, recordId, keepIds.get(i), i);
            }
        }

        for (int i = 0; i < validated.size(); i++) {
            ValidatedImage image = validated.get(i);
            ImageContent content = new ImageContent();
            content.userId = userId;
            content.errorRecordId = errorRecord ? recordId : null;
            content.troubleshootingId = errorRecord ? null : recordId;
            content.fileName = "image." + image.extension();
            content.contentType = image.contentType();
            content.sizeBytes = image.bytes().length;
            content.sortOrder = keepIds.size() + i;
            content.imageData = image.bytes();
            mapper.insert(content);
        }
    }

    private ValidatedImage validate(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_IMAGE_BYTES) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        String originalName = file.getOriginalFilename();
        int extensionSeparator = originalName == null ? -1 : originalName.lastIndexOf('.');
        if (extensionSeparator < 0 || extensionSeparator == originalName.length() - 1) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        String suppliedExtension = originalName.substring(extensionSeparator + 1).toLowerCase(Locale.ROOT);
        if (!Set.of("jpg", "jpeg", "png", "webp").contains(suppliedExtension)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        String contentType;
        String extension;
        if (isPng(bytes)) {
            verifyDecodedImage(bytes, "png");
            contentType = "image/png";
            extension = "png";
        } else if (isJpeg(bytes)) {
            verifyDecodedImage(bytes, "jpeg");
            contentType = "image/jpeg";
            extension = "jpg";
        } else if (isWebp(bytes)) {
            contentType = "image/webp";
            extension = "webp";
        } else {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        if (!extensionMatches(suppliedExtension, extension)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        return new ValidatedImage(bytes, contentType, extension);
    }

    private boolean extensionMatches(String suppliedExtension, String detectedExtension) {
        return "jpeg".equals(suppliedExtension)
                ? "jpg".equals(detectedExtension)
                : suppliedExtension.equals(detectedExtension);
    }

    private void verifyDecodedImage(byte[] bytes, String expectedFormat) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            if (input == null) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                if (!expectedFormat.equalsIgnoreCase(reader.getFormatName())) {
                    throw new BusinessException(ErrorCode.INVALID_INPUT);
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > MAX_IMAGE_PIXELS
                        || reader.read(0) == null) {
                    throw new BusinessException(ErrorCode.INVALID_INPUT);
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    private boolean isPng(byte[] bytes) {
        return bytes.length >= 8
                && (bytes[0] & 0xff) == 0x89
                && bytes[1] == 0x50 && bytes[2] == 0x4e && bytes[3] == 0x47
                && bytes[4] == 0x0d && bytes[5] == 0x0a && bytes[6] == 0x1a && bytes[7] == 0x0a;
    }

    private boolean isJpeg(byte[] bytes) {
        return bytes.length >= 3
                && (bytes[0] & 0xff) == 0xff
                && (bytes[1] & 0xff) == 0xd8
                && (bytes[2] & 0xff) == 0xff;
    }

    private boolean isWebp(byte[] bytes) {
        if (bytes.length < 20
                || !ascii(bytes, 0, "RIFF")
                || !ascii(bytes, 8, "WEBP")) {
            return false;
        }
        long declaredLength = littleEndian32(bytes, 4) + 8;
        if (declaredLength != bytes.length) {
            return false;
        }

        int offset = 12;
        boolean imageFrame = false;
        while (offset + 8 <= bytes.length) {
            String chunk = new String(bytes, offset, 4, java.nio.charset.StandardCharsets.US_ASCII)
                    .toUpperCase(Locale.ROOT);
            long size = littleEndian32(bytes, offset + 4);
            long next = (long) offset + 8 + size + (size & 1);
            if (size == 0 || next > bytes.length) {
                return false;
            }
            if ("VP8 ".equals(chunk) && size >= 10) {
                imageFrame = (bytes[offset + 11] & 0xff) == 0x9d
                        && (bytes[offset + 12] & 0xff) == 0x01
                        && (bytes[offset + 13] & 0xff) == 0x2a;
            } else if ("VP8L".equals(chunk) && size >= 5) {
                imageFrame = (bytes[offset + 8] & 0xff) == 0x2f;
            }
            offset = (int) next;
        }
        return imageFrame && offset == bytes.length;
    }

    private boolean ascii(byte[] bytes, int offset, String value) {
        return new String(bytes, offset, value.length(), java.nio.charset.StandardCharsets.US_ASCII)
                .equals(value);
    }

    private long littleEndian32(byte[] bytes, int offset) {
        return (bytes[offset] & 0xffL)
                | ((bytes[offset + 1] & 0xffL) << 8)
                | ((bytes[offset + 2] & 0xffL) << 16)
                | ((bytes[offset + 3] & 0xffL) << 24);
    }

    private record ValidatedImage(byte[] bytes, String contentType, String extension) {}
}
