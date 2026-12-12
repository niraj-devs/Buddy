package com.buddy.academic.controller;

import com.buddy.academic.dto.QuestionBankFileResponse;
import com.buddy.academic.service.QuestionBankFileService;

import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/academic/question-bank-files")
public class StudentQuestionBankFileController {

    private final QuestionBankFileService questionBankFileService;

    public StudentQuestionBankFileController(
            QuestionBankFileService questionBankFileService
    ) {
        this.questionBankFileService = questionBankFileService;
    }

    @GetMapping
    public ResponseEntity<List<QuestionBankFileResponse>> getStudentFiles(
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                questionBankFileService.getStudentFiles(
                        authentication.getName()
                )
        );
    }

    @GetMapping("/{fileId}/content")
    public ResponseEntity<Resource> getFileContent(
            @PathVariable Long fileId,
            Authentication authentication
    ) {
        return questionBankFileService.getStudentFileContent(
                authentication.getName(),
                fileId
        );
    }
}