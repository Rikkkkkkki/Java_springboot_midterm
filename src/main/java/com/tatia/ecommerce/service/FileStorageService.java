package com.tatia.ecommerce.service;

import com.tatia.ecommerce.exception.FileStorageException;
import com.tatia.ecommerce.exception.InvalidFileException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageService {

    private static final String PRODUCT_IMAGE_FOLDER = "products";

    /** Allowed MIME types and the file extension used when saving them. */
    private static final Map<String, String> ALLOWED_IMAGE_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/gif", "gif",
            "image/webp", "webp"
    );

    private final Path uploadRoot;
    private final long maxImageSizeBytes;

    public FileStorageService(@Value("${app.upload.dir}") String uploadDir,
                              @Value("${app.upload.max-image-size}") DataSize maxImageSize) {
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
        this.maxImageSizeBytes = maxImageSize.toBytes();
    }

    /**
     * Validates and saves a product image under {uploadDir}/products/ with a random unique name.
     *
     * @return the path relative to the upload directory, e.g. "products/1b4e...png"
     */
    public String storeProductImage(MultipartFile file) {
        String extension = validateImage(file);
        String fileName = UUID.randomUUID() + "." + extension;
        Path targetFolder = uploadRoot.resolve(PRODUCT_IMAGE_FOLDER);

        try (InputStream input = file.getInputStream()) {
            Files.createDirectories(targetFolder);
            Files.copy(input, targetFolder.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new FileStorageException("error.file.storageFailed", "Could not save the uploaded file", e);
        }
        log.debug("Stored image {} ({} bytes, {})", fileName, file.getSize(), file.getContentType());
        return PRODUCT_IMAGE_FOLDER + "/" + fileName;
    }

    /** Deletes a previously stored file. A failure here should never break the main operation. */
    public void delete(String relativePath) {
        if (!StringUtils.hasText(relativePath)) {
            return;
        }
        Path file = uploadRoot.resolve(relativePath).normalize();
        if (!file.startsWith(uploadRoot)) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            log.warn("Could not delete file {}", file, e);
        }
    }

    private String validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("error.file.empty", "Please select a non-empty image file to upload");
        }
        if (file.getSize() > maxImageSizeBytes) {
            String maxMegabytes = String.valueOf(DataSize.ofBytes(maxImageSizeBytes).toMegabytes());
            throw new InvalidFileException("error.file.tooLarge",
                    "Image is too large. Maximum allowed size is " + maxMegabytes + " MB", maxMegabytes);
        }

        String contentType = file.getContentType();
        String extension = contentType == null ? null : ALLOWED_IMAGE_TYPES.get(contentType.toLowerCase());
        if (extension == null) {
            throw new InvalidFileException("error.file.unsupportedType",
                    "Unsupported file type '" + contentType + "'. Allowed types: JPEG, PNG, GIF, WEBP",
                    String.valueOf(contentType));
        }

        String originalExtension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        if (originalExtension == null || !isAllowedExtension(originalExtension.toLowerCase())) {
            throw new InvalidFileException("error.file.invalidExtension",
                    "File name must end with .jpg, .jpeg, .png, .gif or .webp");
        }
        return extension;
    }

    private boolean isAllowedExtension(String extension) {
        return extension.equals("jpeg") || ALLOWED_IMAGE_TYPES.containsValue(extension);
    }
}
