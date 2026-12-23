package com.buddy.academic.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
@ConditionalOnProperty(
        prefix = "buddy.storage",
        name = "provider",
        havingValue = "local",
        matchIfMissing = true
)
public class LocalQuestionBankFileStorage implements QuestionBankFileStorage {

    private final Path storageDirectory;

    public LocalQuestionBankFileStorage(
            @Value("${buddy.upload.question-bank.directory:uploads/question-banks}")
            String storageDirectory
    ) {
        this.storageDirectory = Paths.get(storageDirectory)
                .toAbsolutePath()
                .normalize();
    }

    @Override
    public void store(String key, byte[] content, String contentType)
            throws IOException {
        Path destination = resolvePath(key);

        Files.createDirectories(storageDirectory);
        Files.write(destination, content);
    }

    @Override
    public byte[] read(String key) throws IOException {
        Path source = resolvePath(key);

        if (!Files.isRegularFile(source)) {
            throw new java.nio.file.NoSuchFileException(source.toString());
        }

        return Files.readAllBytes(source);
    }

    @Override
    public void delete(String key) throws IOException {
        Files.deleteIfExists(resolvePath(key));
    }

    private Path resolvePath(String key) throws IOException {
        if (key == null || key.isBlank()) {
            throw new IOException("Storage key is required");
        }

        Path resolved = storageDirectory.resolve(key).normalize();

        if (resolved.equals(storageDirectory)
                || !resolved.startsWith(storageDirectory)) {
            throw new IOException("Invalid storage key");
        }

        return resolved;
    }
}