package com.buddy.development.controller;

import com.buddy.development.dto.AdminSkillResponse;
import com.buddy.development.entity.Skill;
import com.buddy.development.repository.SkillRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Locale;

@RestController
@RequestMapping("/api/admin/skills")
public class AdminSkillController {

    private final SkillRepository skillRepository;

    public AdminSkillController(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @GetMapping
    public List<AdminSkillResponse> getAllSkills() {
        return skillRepository.findAll(Sort.by(Sort.Direction.ASC, "name"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminSkillResponse createSkill(
            @RequestBody Map<String, String> request) {

        String name = required(request, "name");
        String category = validCategory(required(request, "category"));

        if (skillRepository.existsByName(name)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "A skill with this name already exists");
        }

        Skill skill = new Skill();
        skill.setName(name);
        skill.setCategory(category);
        skill.setDescription(clean(request.get("description")));

        return toResponse(skillRepository.save(skill));
    }

    @PutMapping("/{id}")
    public AdminSkillResponse updateSkill(
            @PathVariable Long id,
            @RequestBody Map<String, String> request) {

        Skill skill = skillRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Skill not found"));

        String name = required(request, "name");
        String category = validCategory(required(request, "category"));

        skillRepository.findByName(name).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "A skill with this name already exists");
            }
        });

        skill.setName(name);
        skill.setCategory(category);
        skill.setDescription(clean(request.get("description")));

        return toResponse(skillRepository.save(skill));
    }

    private String required(Map<String, String> request, String field) {
        String value = request.get(field);
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, field + " is required");
        }
        value = value.trim();
        if (field.equals("name") && value.length() > 150) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill name cannot exceed 150 characters");
        }
        return value;
    }

    private String validCategory(String value) {
        String category = value.toUpperCase(Locale.ROOT);
        if (!Set.of("LANGUAGE", "FRAMEWORK", "LIBRARY", "DATABASE", "TOOL", "CONCEPT", "PLATFORM").contains(category)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid skill category");
        }
        return category;
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private AdminSkillResponse toResponse(Skill skill) {
        return new AdminSkillResponse(
                skill.getId(),
                skill.getName(),
                skill.getCategory(),
                skill.getDescription()
        );
    }
}