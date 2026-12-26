package com.buddy.development.controller;

import com.buddy.development.dto.CareerPathResponse;
import com.buddy.development.dto.RoadmapResponse;
import com.buddy.development.dto.RoadmapSkillResponse;
import com.buddy.development.dto.RoadmapProjectResponse;
import com.buddy.development.dto.RoadmapResourceResponse;
import com.buddy.development.service.CareerRoadmapService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/development")
public class CareerRoadmapController {

    private final CareerRoadmapService careerRoadmapService;

    public CareerRoadmapController(
            CareerRoadmapService careerRoadmapService
    ) {
        this.careerRoadmapService = careerRoadmapService;
    }

    @GetMapping("/career-paths")
    public List<CareerPathResponse> getCareerPaths() {
        return careerRoadmapService.getActiveCareerPaths();
    }

    @GetMapping("/career-paths/{careerPathId}/roadmaps")
    public List<RoadmapResponse> getRoadmaps(
            @PathVariable Long careerPathId
    ) {
        return careerRoadmapService.getActiveRoadmaps(careerPathId);
    }

    @GetMapping("/roadmaps/{roadmapId}/skills")
    public List<RoadmapSkillResponse> getRoadmapSkills(
            @PathVariable Long roadmapId
    ) {
        return careerRoadmapService.getRoadmapSkills(roadmapId);
    }

    @GetMapping("/roadmaps/{roadmapId}/skills/me")
    public List<RoadmapSkillResponse> getMyRoadmapSkills(
            @PathVariable Long roadmapId,
            Authentication authentication
    ) {
        return careerRoadmapService.getPersonalizedRoadmapSkills(
                roadmapId,
                authentication.getName()
        );
    }

    @GetMapping("/roadmaps/{roadmapId}/projects/me")
    public List<RoadmapProjectResponse> getMyRoadmapProjects(
            @PathVariable Long roadmapId,
            Authentication authentication
    ) {
        return careerRoadmapService.getPersonalizedRoadmapProjects(
                roadmapId,
                authentication.getName()
        );
    }

    @GetMapping("/roadmap-skills/{roadmapSkillId}/resources/me")
    public List<RoadmapResourceResponse> getMyRoadmapResources(
            @PathVariable Long roadmapSkillId,
            Authentication authentication
    ) {
        return careerRoadmapService.getPersonalizedRoadmapResources(
                roadmapSkillId,
                authentication.getName()
        );
    }
}
