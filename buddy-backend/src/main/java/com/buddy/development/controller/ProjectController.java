package com.buddy.development.controller;

import com.buddy.development.dto.CreateProjectRequest;
import com.buddy.development.dto.ProjectResponse;
import com.buddy.development.dto.UpdateProjectRequest;
import com.buddy.development.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse create(
            @Valid @RequestBody CreateProjectRequest request,
            Authentication authentication
    ) {
        return projectService.create(
                authentication.getName(),
                request
        );
    }

    @GetMapping
    public List<ProjectResponse> getMyProjects(
            Authentication authentication
    ) {
        return projectService.getMyProjects(authentication.getName());
    }

    @GetMapping("/{id}")
    public ProjectResponse getProject(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return projectService.getProject(
                authentication.getName(),
                id
        );
    }

    @PutMapping("/{id}")
    public ProjectResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProjectRequest request,
            Authentication authentication
    ) {
        return projectService.update(
                authentication.getName(),
                id,
                request
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long id,
            Authentication authentication
    ) {
        projectService.delete(
                authentication.getName(),
                id
        );
    }
}