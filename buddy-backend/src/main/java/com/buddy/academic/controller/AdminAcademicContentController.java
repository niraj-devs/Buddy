package com.buddy.academic.controller;

import com.buddy.academic.dto.AdminPyqDetailsRequest;
import com.buddy.academic.dto.AdminQuestionRequest;
import com.buddy.academic.dto.AdminResourceRequest;
import com.buddy.academic.service.AdminAcademicContentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/academic")
@Validated
public class AdminAcademicContentController {

    private final AdminAcademicContentService service;

    public AdminAcademicContentController(AdminAcademicContentService service) {
        this.service = service;
    }

    // -------------------- TOPIC RESOURCES --------------------

    @GetMapping("/topics/{topicId}/resources")
    public List<Map<String, Object>> getResources(
            @PathVariable @Positive Long topicId) {
        return service.getResources(topicId);
    }

    @PostMapping("/resources")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createResource(
            @Valid @RequestBody AdminResourceRequest request) {
        return service.createResource(request);
    }

    @PutMapping("/resources/{id}")
    public Map<String, Object> updateResource(
            @PathVariable @Positive Long id,
            @Valid @RequestBody AdminResourceRequest request) {
        return service.updateResource(id, request);
    }

    @DeleteMapping("/resources/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteResource(@PathVariable @Positive Long id) {
        service.deleteResource(id);
    }

    // -------------------- QUESTION BANK --------------------

    @GetMapping("/topics/{topicId}/questions")
    public List<Map<String, Object>> getQuestions(
            @PathVariable @Positive Long topicId) {
        return service.getQuestions(topicId);
    }

    @PostMapping("/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createQuestion(
            @Valid @RequestBody AdminQuestionRequest request) {
        return service.createQuestion(request);
    }

    @PutMapping("/questions/{id}")
    public Map<String, Object> updateQuestion(
            @PathVariable @Positive Long id,
            @Valid @RequestBody AdminQuestionRequest request) {
        return service.updateQuestion(id, request);
    }

    @DeleteMapping("/questions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuestion(@PathVariable @Positive Long id) {
        service.deleteQuestion(id);
    }

    // -------------------- PYQ DETAILS --------------------

    @GetMapping("/questions/{questionId}/pyq-details")
    public Map<String, Object> getPyqDetails(
            @PathVariable @Positive Long questionId) {
        return service.getPyqDetails(questionId);
    }

    @PutMapping("/questions/{questionId}/pyq-details")
    public Map<String, Object> savePyqDetails(
            @PathVariable @Positive Long questionId,
            @Valid @RequestBody AdminPyqDetailsRequest request) {
        return service.savePyqDetails(questionId, request);
    }

    @DeleteMapping("/questions/{questionId}/pyq-details")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePyqDetails(
            @PathVariable @Positive Long questionId) {
        service.deletePyqDetails(questionId);
    }
}
