package com.buddy.academic.controller;

import com.buddy.academic.dto.QuestionBankAllocationRequest;
import com.buddy.academic.dto.QuestionBankFileResponse;
import com.buddy.academic.service.QuestionBankFileService;

import jakarta.validation.Valid;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin/academic/question-bank-files")
public class AdminQuestionBankFileController {

    private final QuestionBankFileService questionBankFileService;

    public AdminQuestionBankFileController(
            QuestionBankFileService questionBankFileService
    ) {
        this.questionBankFileService = questionBankFileService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<QuestionBankFileResponse> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam("sectionId") Long sectionId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                questionBankFileService.uploadFile(
                        authentication.getName(),
                        file,
                        sectionId
                )
        );
    }

    @GetMapping
    public ResponseEntity<List<QuestionBankFileResponse>> getAllFiles() {
        return ResponseEntity.ok(
                questionBankFileService.getAllFiles()
        );
    }

    @PostMapping("/{fileId}/allocations")
    public ResponseEntity<QuestionBankFileResponse> allocateFile(
            @PathVariable Long fileId,
            @Valid @RequestBody QuestionBankAllocationRequest request
    ) {
        return ResponseEntity.ok(
                questionBankFileService.allocateFile(
                        fileId,
                        request.sectionId()
                )
        );
    }

    @DeleteMapping("/{fileId}")
    public ResponseEntity<Void> deleteFile(
            @PathVariable Long fileId
    ) {
        questionBankFileService.deleteFile(fileId);
        return ResponseEntity.noContent().build();
    }
}