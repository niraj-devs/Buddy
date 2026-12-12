package com.buddy.academic.controller;

import com.buddy.academic.dto.*;
import com.buddy.academic.service.AdminAcademicService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/academic")
@Validated
public class AdminAcademicController {

    private final AdminAcademicService service;

    public AdminAcademicController(AdminAcademicService service) {
        this.service = service;
    }

    // COLLEGES
    @GetMapping("/colleges")
    public List<Map<String, Object>> getColleges() {
        return service.getColleges();
    }

    @PostMapping("/colleges")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createCollege(@Valid @RequestBody AdminCollegeRequest r) {
        return service.createCollege(r);
    }

    @PutMapping("/colleges/{id}")
    public Map<String, Object> updateCollege(
            @PathVariable @Positive Long id,
            @Valid @RequestBody AdminCollegeRequest r) {
        return service.updateCollege(id, r);
    }

    @DeleteMapping("/colleges/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCollege(@PathVariable @Positive Long id) {
        service.deleteCollege(id);
    }

    // BRANCHES
    @GetMapping("/colleges/{collegeId}/branches")
    public List<Map<String, Object>> getBranches(@PathVariable @Positive Long collegeId) {
        return service.getBranches(collegeId);
    }

    @PostMapping("/branches")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createBranch(@Valid @RequestBody AdminBranchRequest r) {
        return service.createBranch(r);
    }

    @PutMapping("/branches/{id}")
    public Map<String, Object> updateBranch(
            @PathVariable @Positive Long id,
            @Valid @RequestBody AdminBranchRequest r) {
        return service.updateBranch(id, r);
    }

    @DeleteMapping("/branches/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBranch(@PathVariable @Positive Long id) {
        service.deleteBranch(id);
    }

    // SEMESTERS
    @GetMapping("/branches/{branchId}/semesters")
    public List<Map<String, Object>> getSemesters(@PathVariable @Positive Long branchId) {
        return service.getSemesters(branchId);
    }

    @PostMapping("/semesters")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createSemester(@Valid @RequestBody AdminSemesterRequest r) {
        return service.createSemester(r);
    }

    @PutMapping("/semesters/{id}")
    public Map<String, Object> updateSemester(
            @PathVariable @Positive Long id,
            @Valid @RequestBody AdminSemesterRequest r) {
        return service.updateSemester(id, r);
    }

    @DeleteMapping("/semesters/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSemester(@PathVariable @Positive Long id) {
        service.deleteSemester(id);
    }

    // SUBJECTS
    @GetMapping("/semesters/{semesterId}/subjects")
    public List<Map<String, Object>> getSubjects(@PathVariable @Positive Long semesterId) {
        return service.getSubjects(semesterId);
    }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createSubject(@Valid @RequestBody AdminSubjectRequest r) {
        return service.createSubject(r);
    }

    @PutMapping("/subjects/{id}")
    public Map<String, Object> updateSubject(
            @PathVariable @Positive Long id,
            @Valid @RequestBody AdminSubjectRequest r) {
        return service.updateSubject(id, r);
    }

    @DeleteMapping("/subjects/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubject(@PathVariable @Positive Long id) {
        service.deleteSubject(id);
    }

    // SECTIONS
    @GetMapping("/semesters/{semesterId}/sections")
    public List<Map<String, Object>> getSections(@PathVariable @Positive Long semesterId) {
        return service.getSections(semesterId);
    }

    @PostMapping("/sections")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createSection(@Valid @RequestBody AdminSectionRequest r) {
        return service.createSection(r);
    }

    @PutMapping("/sections/{id}")
    public Map<String, Object> updateSection(
            @PathVariable @Positive Long id,
            @Valid @RequestBody AdminSectionRequest r) {
        return service.updateSection(id, r);
    }

    @DeleteMapping("/sections/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSection(@PathVariable @Positive Long id) {
        service.deleteSection(id);
    }

    // UNITS
    @GetMapping("/subjects/{subjectId}/units")
    public List<Map<String, Object>> getUnits(@PathVariable @Positive Long subjectId) {
        return service.getUnits(subjectId);
    }

    @PostMapping("/units")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createUnit(@Valid @RequestBody AdminUnitRequest r) {
        return service.createUnit(r);
    }

    @PutMapping("/units/{id}")
    public Map<String, Object> updateUnit(
            @PathVariable @Positive Long id,
            @Valid @RequestBody AdminUnitRequest r) {
        return service.updateUnit(id, r);
    }

    @DeleteMapping("/units/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUnit(@PathVariable @Positive Long id) {
        service.deleteUnit(id);
    }

    // TOPICS
    @GetMapping("/units/{unitId}/topics")
    public List<Map<String, Object>> getTopics(@PathVariable @Positive Long unitId) {
        return service.getTopics(unitId);
    }

    @PostMapping("/topics")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createTopic(@Valid @RequestBody AdminTopicRequest r) {
        return service.createTopic(r);
    }

    @PutMapping("/topics/{id}")
    public Map<String, Object> updateTopic(
            @PathVariable @Positive Long id,
            @Valid @RequestBody AdminTopicRequest r) {
        return service.updateTopic(id, r);
    }

    @DeleteMapping("/topics/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTopic(@PathVariable @Positive Long id) {
        service.deleteTopic(id);
    }

    // PREREQUISITES
    @PutMapping("/topics/{topicId}/prerequisites")
    public Map<String, Object> replacePrerequisites(
            @PathVariable @Positive Long topicId,
            @RequestBody @NotEmpty List<@Positive Long> prerequisiteIds) {
        return service.replacePrerequisites(topicId, prerequisiteIds);
    }
}