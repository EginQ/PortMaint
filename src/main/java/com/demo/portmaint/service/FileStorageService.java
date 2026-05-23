package com.demo.portmaint.service;

import com.demo.portmaint.dto.ImageUploadResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    public ImageUploadResponse storeDefectImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("image file is required");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("image size must be <= 5MB");
        }

        String extension = resolveExtension(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("only jpg, jpeg, png, webp are allowed");
        }

        String fileName = UUID.randomUUID() + "." + extension;
        String datePath = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        Path targetDir = Paths.get("uploads", "defects", datePath).toAbsolutePath().normalize();
        Path targetFile = targetDir.resolve(fileName).normalize();

        if (!targetFile.startsWith(targetDir)) {
            throw new IllegalArgumentException("invalid file path");
        }

        try {
            Files.createDirectories(targetDir);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("failed to store image", ex);
        }

        return new ImageUploadResponse(
                fileName,
                "/uploads/defects/" + datePath + "/" + fileName
        );
    }

    private String resolveExtension(String originalFilename) {
        String cleanName = StringUtils.hasText(originalFilename) ? originalFilename.trim() : "";
        int lastDotIndex = cleanName.lastIndexOf('.');
        if (lastDotIndex < 0 || lastDotIndex == cleanName.length() - 1) {
            return "";
        }
        return cleanName.substring(lastDotIndex + 1).toLowerCase();
    }
}
