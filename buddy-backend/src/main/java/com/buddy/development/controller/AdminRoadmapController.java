package com.buddy.development.controller;

import com.buddy.development.service.AdminRoadmapService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/roadmaps")
public class AdminRoadmapController {

    private final AdminRoadmapService service;

    public AdminRoadmapController(AdminRoadmapService service) {
        this.service = service;
    }

    @GetMapping("/career-paths")
    public List<Map<String, Object>> getCareerPaths() {
        return service.getCareerPaths();
    }

    @PostMapping("/career-paths")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createCareerPath(@RequestBody Map<String, String> request) {
        return service.createCareerPath(request);
    }

    @PutMapping("/career-paths/{id}")
    public Map<String, Object> updateCareerPath(
            @PathVariable Long id,
            @RequestBody Map<String, String> request) {
        return service.updateCareerPath(id, request);
    }

    @PatchMapping("/career-paths/{id}/status")
    public Map<String, Object> setCareerPathStatus(
            @PathVariable Long id,
            @RequestParam boolean active) {
        return service.setCareerPathStatus(id, active);
    }

    @GetMapping("/career-paths/{careerPathId}/roadmaps")
    public List<Map<String, Object>> getRoadmaps(@PathVariable Long careerPathId) {
        return service.getRoadmaps(careerPathId);
    }

    @PostMapping("/career-paths/{careerPathId}/roadmaps")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createRoadmap(
            @PathVariable Long careerPathId,
            @RequestBody Map<String, Object> request) {
        return service.createRoadmap(careerPathId, request);
    }

    @PutMapping("/{roadmapId}")
    public Map<String, Object> updateRoadmap(
            @PathVariable Long roadmapId,
            @RequestBody Map<String, Object> request) {
        return service.updateRoadmap(roadmapId, request);
    }

    @PatchMapping("/{roadmapId}/status")
    public Map<String, Object> setRoadmapStatus(
            @PathVariable Long roadmapId,
            @RequestParam boolean active) {
        return service.setRoadmapStatus(roadmapId, active);
    }

    @GetMapping("/{roadmapId}/skills")
    public List<Map<String, Object>> getRoadmapSkills(@PathVariable Long roadmapId) {
        return service.getRoadmapSkills(roadmapId);
    }

    @PostMapping("/{roadmapId}/skills")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addSkill(
            @PathVariable Long roadmapId,
            @RequestBody Map<String, Object> request) {

        Long skillId = Long.valueOf(request.get("skillId").toString());
        Integer sequence = request.get("sequenceOrder") == null
                ? null
                : Integer.valueOf(request.get("sequenceOrder").toString());
        boolean core = request.get("core") == null
                || Boolean.parseBoolean(request.get("core").toString());

        return service.addSkill(roadmapId, skillId, sequence, core);
    }

    @DeleteMapping("/{roadmapId}/skills/{skillId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeSkill(
            @PathVariable Long roadmapId,
            @PathVariable Long skillId) {
        service.removeSkill(roadmapId, skillId);
    }

    @PutMapping("/{roadmapId}/skills/order")
    public List<Map<String, Object>> reorderSkills(
            @PathVariable Long roadmapId,
            @RequestBody List<Map<String, Object>> items) {
        return service.reorderSkills(roadmapId, items);
    }

    @GetMapping("/skills/{skillId}/prerequisites")
    public List<Map<String, Object>> getPrerequisites(@PathVariable Long skillId) {
        return service.getPrerequisites(skillId);
    }

    @PostMapping("/skills/{skillId}/prerequisites")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> addPrerequisite(
            @PathVariable Long skillId,
            @RequestBody Map<String, Object> request) {
        Long prerequisiteSkillId = Long.valueOf(request.get("prerequisiteSkillId").toString());
        return service.addPrerequisite(skillId, prerequisiteSkillId);
    }

    @DeleteMapping("/prerequisites/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removePrerequisite(@PathVariable Long id) {
        service.removePrerequisite(id);
    }
}