package com.buddy.development.controller;

import com.buddy.development.dto.AdminSkillResponse;
import com.buddy.development.repository.SkillRepository;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
                .map(skill -> new AdminSkillResponse(
                        skill.getId(),
                        skill.getName(),
                        skill.getCategory(),
                        skill.getDescription()
                ))
                .toList();
    }
}