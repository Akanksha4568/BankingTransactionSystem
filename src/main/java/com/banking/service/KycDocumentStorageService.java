
package com.banking.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Service
public class KycDocumentStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES =
            new HashSet<>();

    static {
        ALLOWED_CONTENT_TYPES.add("application/pdf");
        ALLOWED_CONTENT_TYPES.add("image/jpeg");
        ALLOWED_CONTENT_TYPES.add("image/png");
    }

    private final Path uploadDirectory;

    public KycDocumentStorageService(
            @Value("${banking.kyc.upload-dir}") String uploadDir) {

        this.uploadDirectory = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize();
    }

    public String storeDocument(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "Please upload a document.");
        }

        if (file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException(
                    "Document size must not exceed 5 MB.");
        }

        String contentType = file.getContentType();

        if (contentType == null ||
                !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {

            throw new IllegalArgumentException(
                    "Only PDF, JPG and PNG documents are allowed.");
        }

        try {
            Files.createDirectories(uploadDirectory);

            String extension;

            if ("application/pdf".equalsIgnoreCase(contentType)) {
                extension = ".pdf";
            } else if ("image/jpeg".equalsIgnoreCase(contentType)) {
                extension = ".jpg";
            } else if ("image/png".equalsIgnoreCase(contentType)) {
                extension = ".png";
            } else {
                throw new IllegalArgumentException(
                        "Unsupported document format.");
            }

            String storedFileName = UUID.randomUUID() + extension;

            Path destination = uploadDirectory
                    .resolve(storedFileName)
                    .normalize();

            if (!destination.startsWith(uploadDirectory)) {
                throw new IllegalArgumentException(
                        "Invalid document path.");
            }

            Files.copy(file.getInputStream(), destination);

            return storedFileName;

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not store the uploaded document.",
                    exception
            );
        }
    }
    public Resource loadDocument(String fileName) {

        try {
            Path filePath = uploadDirectory
                    .resolve(fileName)
                    .normalize();

            if (!filePath.startsWith(uploadDirectory)) {
                throw new IllegalArgumentException(
                        "Invalid document path."
                );
            }

            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new IllegalArgumentException(
                        "Document not found."
                );
            }

            return resource;

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not load the document.",
                    exception
            );
        }
    }
}
