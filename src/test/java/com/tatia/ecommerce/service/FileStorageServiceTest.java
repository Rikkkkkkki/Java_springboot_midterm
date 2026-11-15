package com.tatia.ecommerce.service;

import com.tatia.ecommerce.exception.InvalidFileException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {

    @TempDir
    private Path uploadDir;

    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        fileStorageService = new FileStorageService(uploadDir.toString(), DataSize.ofKilobytes(1));
    }

    @Test
    void storesImageUnderProductsFolderWithUniqueName() throws Exception {
        byte[] content = {1, 2, 3, 4};
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", content);

        String firstPath = fileStorageService.storeProductImage(file);
        String secondPath = fileStorageService.storeProductImage(file);

        assertThat(firstPath).startsWith("products/").endsWith(".png");
        assertThat(firstPath).isNotEqualTo(secondPath);
        assertThat(Files.readAllBytes(uploadDir.resolve(firstPath))).isEqualTo(content);
    }

    @Test
    void rejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> fileStorageService.storeProductImage(file))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("non-empty");
    }

    @Test
    void rejectsUnsupportedContentType() {
        MockMultipartFile file = new MockMultipartFile("file", "notes.txt", "text/plain", "hello".getBytes());

        assertThatThrownBy(() -> fileStorageService.storeProductImage(file))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("Unsupported file type");
    }

    @Test
    void rejectsImageContentTypeWithWrongExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "script.exe", "image/png", new byte[]{1});

        assertThatThrownBy(() -> fileStorageService.storeProductImage(file))
                .isInstanceOf(InvalidFileException.class);
    }

    @Test
    void rejectsFileLargerThanLimit() {
        MockMultipartFile file = new MockMultipartFile("file", "big.jpg", "image/jpeg", new byte[2048]);

        assertThatThrownBy(() -> fileStorageService.storeProductImage(file))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("too large");
    }

    @Test
    void deleteRemovesStoredFile() {
        MockMultipartFile file = new MockMultipartFile("file", "photo.jpeg", "image/jpeg", new byte[]{9});
        String path = fileStorageService.storeProductImage(file);

        fileStorageService.delete(path);

        assertThat(uploadDir.resolve(path)).doesNotExist();
    }
}
