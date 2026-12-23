package com.buddy.academic.service;

import com.buddy.academic.dto.QuestionBankFileResponse;
import com.buddy.academic.dto.QuestionBankSectionResponse;
import com.buddy.academic.entity.QuestionBankAllocation;
import com.buddy.academic.entity.QuestionBankFile;
import com.buddy.academic.entity.Section;
import com.buddy.academic.repository.QuestionBankAllocationRepository;
import com.buddy.academic.repository.QuestionBankFileRepository;
import com.buddy.academic.repository.SectionRepository;
import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;

import jakarta.transaction.Transactional;

import org.springframework.beans.factory.annotation.Value;
import com.buddy.academic.storage.QuestionBankFileStorage;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@Transactional
public class QuestionBankFileService {

    private static final long DEFAULT_MAX_FILE_SIZE = 10L * 1024L * 1024L;

    private final QuestionBankFileRepository fileRepository;
    private final QuestionBankAllocationRepository allocationRepository;
    private final SectionRepository sectionRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final QuestionBankFileStorage fileStorage;

    @Value("${buddy.upload.question-bank.max-file-size:10485760}")
    private long maxFileSize;

    public QuestionBankFileService(
            QuestionBankFileRepository fileRepository,
            QuestionBankAllocationRepository allocationRepository,
            SectionRepository sectionRepository,
            UserRepository userRepository,
            StudentRepository studentRepository,
            QuestionBankFileStorage fileStorage
    ) {
        this.fileRepository = fileRepository;
        this.allocationRepository = allocationRepository;
        this.sectionRepository = sectionRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.fileStorage = fileStorage;
    }

    public QuestionBankFileResponse uploadFile(
            String adminEmail,
            MultipartFile multipartFile,
            Long sectionId
    ) {
        if (multipartFile == null || multipartFile.isEmpty()) {
            throw badRequest("Please select a file");
        }

        if (sectionId == null) {
            throw badRequest("Section is required");
        }

        long effectiveLimit = maxFileSize > 0
                ? maxFileSize
                : DEFAULT_MAX_FILE_SIZE;

        if (multipartFile.getSize() > effectiveLimit) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "File size exceeds the permitted limit"
            );
        }

        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> notFound("Section not found"));

        User admin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> notFound("Admin user not found"));

        String originalFilename = sanitizeFilename(
                multipartFile.getOriginalFilename()
        );

        String extension = getValidatedExtension(originalFilename);

        byte[] bytes;

        try {
            bytes = multipartFile.getBytes();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to read uploaded file"
            );
        }

        validateFileSignature(bytes, extension);

        String storedFilename = UUID.randomUUID() + extension;
        String contentType = getContentType(extension);

        try {
            fileStorage.store(storedFilename, bytes, contentType);
            registerUploadRollbackCleanup(storedFilename);

            QuestionBankFile questionBankFile = new QuestionBankFile();
            questionBankFile.setOriginalFilename(originalFilename);
            questionBankFile.setStoredFilename(storedFilename);
            questionBankFile.setContentType(contentType);
            questionBankFile.setFileSize((long) bytes.length);
            questionBankFile.setUploadedBy(admin);

            fileRepository.save(questionBankFile);

            QuestionBankAllocation allocation =
                    new QuestionBankAllocation();

            allocation.setFile(questionBankFile);
            allocation.setSection(section);

            allocationRepository.save(allocation);

            return toResponse(questionBankFile, List.of(section));

        } catch (IOException | RuntimeException exception) {
            try {
                fileStorage.delete(storedFilename);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }

            if (exception instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to store uploaded file",
                    exception
            );
        }
    }

    public List<QuestionBankFileResponse> getAllFiles() {
        return fileRepository.findAll()
                .stream()
                .map(file -> toResponse(
                        file,
                        allocationRepository.findByFileId(file.getId())
                                .stream()
                                .map(QuestionBankAllocation::getSection)
                                .toList()
                ))
                .toList();
    }

    public QuestionBankFileResponse allocateFile(
            Long fileId,
            Long sectionId
    ) {
        QuestionBankFile file = fileRepository.findById(fileId)
                .orElseThrow(() -> notFound("Question bank file not found"));

        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> notFound("Section not found"));

        if (allocationRepository.findByFileIdAndSectionId(
                fileId, sectionId
        ).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "File is already allocated to this section"
            );
        }

        QuestionBankAllocation allocation = new QuestionBankAllocation();
        allocation.setFile(file);
        allocation.setSection(section);

        allocationRepository.save(allocation);

        List<Section> sections = allocationRepository.findByFileId(fileId)
                .stream()
                .map(QuestionBankAllocation::getSection)
                .toList();

        return toResponse(file, sections);
    }

    public List<QuestionBankFileResponse> getStudentFiles(String studentEmail) {
        Student student = getStudentByEmail(studentEmail);

        if (student.getSection() == null) {
            return List.of();
        }

        Section section = student.getSection();

        return allocationRepository
                .findBySectionIdOrderByAllocatedAtDesc(section.getId())
                .stream()
                .map(allocation -> toResponse(
                        allocation.getFile(),
                        List.of(section)
                ))
                .toList();
    }

    public ResponseEntity<Resource> getStudentFileContent(
            String studentEmail,
            Long fileId
    ) {
        Student student = getStudentByEmail(studentEmail);

        if (student.getSection() == null) {
            throw notFound("File not found");
        }

        Long sectionId = student.getSection().getId();

        QuestionBankAllocation allocation =
                allocationRepository.findByFileIdAndSectionId(
                        fileId,
                        sectionId
                ).orElseThrow(() -> notFound("File not found"));

        QuestionBankFile file = allocation.getFile();

        byte[] content;

        try {
            content = fileStorage.read(file.getStoredFilename());
        } catch (java.nio.file.NoSuchFileException exception) {
            throw notFound("File content not found");
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to read file content",
                    exception
            );
        }

        Resource resource = new ByteArrayResource(content);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.getContentType()))
                .contentLength(file.getFileSize())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename(
                                        file.getOriginalFilename(),
                                        StandardCharsets.UTF_8
                                )
                                .build()
                                .toString()
                )
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                .body(resource);
    }

    public void deleteFile(Long fileId) {
        QuestionBankFile file = fileRepository.findById(fileId)
                .orElseThrow(() -> notFound("Question bank file not found"));

        String storedFilename = file.getStoredFilename();

        fileRepository.delete(file);

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        try {
                            fileStorage.delete(storedFilename);
                        } catch (IOException exception) {
                            java.util.logging.Logger
                                    .getLogger(QuestionBankFileService.class.getName())
                                    .severe("Unable to delete stored question bank file: "
                                            + storedFilename);
                        }
                    }
                }
        );
    }

    private void registerUploadRollbackCleanup(String storedFilename) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status == TransactionSynchronization.STATUS_ROLLED_BACK) {
                            try {
                                fileStorage.delete(storedFilename);
                            } catch (IOException exception) {
                                java.util.logging.Logger
                                        .getLogger(QuestionBankFileService.class.getName())
                                        .severe("Unable to clean up rolled-back question bank upload: "
                                                + storedFilename);
                            }
                        }
                    }
                }
        );
    }

    private Student getStudentByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> notFound("User not found"));

        return studentRepository.findByUserId(user.getId())
                .orElseThrow(() -> notFound("Student profile not found"));
    }
    private String sanitizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            throw badRequest("Original filename is required");
        }

        String sanitized = filename.replace('\\', '/');
        sanitized = sanitized.substring(sanitized.lastIndexOf('/') + 1);
        sanitized = sanitized.replaceAll("[\\p{Cntrl}]", "").trim();

        if (sanitized.isBlank() || sanitized.length() > 255) {
            throw badRequest("Invalid filename");
        }

        return sanitized;
    }

    private String getValidatedExtension(String filename) {
        int dot = filename.lastIndexOf('.');

        if (dot < 0) {
            throw badRequest("Only PDF, JPG, JPEG and PNG files are allowed");
        }

        String extension = filename.substring(dot).toLowerCase(Locale.ROOT);

        if (!List.of(".pdf", ".jpg", ".jpeg", ".png").contains(extension)) {
            throw badRequest("Only PDF, JPG, JPEG and PNG files are allowed");
        }

        return extension;
    }

    private void validateFileSignature(byte[] bytes, String extension) {
        boolean valid = switch (extension) {
            case ".pdf" -> startsWith(bytes, new byte[]{
                    0x25, 0x50, 0x44, 0x46, 0x2D
            });
            case ".jpg", ".jpeg" -> startsWith(bytes, new byte[]{
                    (byte) 0xFF, (byte) 0xD8, (byte) 0xFF
            });
            case ".png" -> startsWith(bytes, new byte[]{
                    (byte) 0x89, 0x50, 0x4E, 0x47,
                    0x0D, 0x0A, 0x1A, 0x0A
            });
            default -> false;
        };

        if (!valid) {
            throw badRequest(
                    "File content does not match its extension"
            );
        }
    }

    private boolean startsWith(byte[] actual, byte[] signature) {
        if (actual.length < signature.length) {
            return false;
        }

        for (int i = 0; i < signature.length; i++) {
            if (actual[i] != signature[i]) {
                return false;
            }
        }

        return true;
    }

    private String getContentType(String extension) {
        return switch (extension) {
            case ".pdf" -> "application/pdf";
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".png" -> "image/png";
            default -> "application/octet-stream";
        };
    }

    private QuestionBankFileResponse toResponse(
            QuestionBankFile file,
            List<Section> sections
    ) {
        List<QuestionBankSectionResponse> allocatedSections =
                sections.stream()
                        .map(section -> new QuestionBankSectionResponse(
                                section.getId(),
                                section.getName()
                        ))
                        .toList();

        return new QuestionBankFileResponse(
                file.getId(),
                file.getOriginalFilename(),
                file.getContentType(),
                file.getFileSize(),
                file.getCreatedAt(),
                allocatedSections
        );
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                message
        );
    }
}