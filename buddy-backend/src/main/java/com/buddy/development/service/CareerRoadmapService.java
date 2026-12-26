package com.buddy.development.service;

import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.development.dto.CareerPathResponse;
import com.buddy.development.dto.RoadmapResponse;
import com.buddy.development.dto.RoadmapSkillResponse;
import com.buddy.development.dto.RoadmapProjectResponse;
import com.buddy.development.dto.RoadmapResourceResponse;
import com.buddy.development.entity.CareerPath;
import com.buddy.development.entity.Roadmap;
import com.buddy.development.entity.RoadmapSkill;
import com.buddy.development.entity.RoadmapProject;
import com.buddy.development.entity.RoadmapResource;
import com.buddy.development.entity.StudentSkill;
import com.buddy.development.repository.CareerPathRepository;
import com.buddy.development.repository.RoadmapRepository;
import com.buddy.development.repository.RoadmapSkillRepository;
import com.buddy.development.repository.RoadmapProjectRepository;
import com.buddy.development.repository.RoadmapResourceRepository;
import com.buddy.development.repository.StudentSkillRepository;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class CareerRoadmapService {

    private final CareerPathRepository careerPathRepository;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapSkillRepository roadmapSkillRepository;
    private final RoadmapProjectRepository roadmapProjectRepository;
    private final RoadmapResourceRepository roadmapResourceRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final SkillUnlockService skillUnlockService;
    private final SkillProgressCalculationService progressCalculationService;

    public CareerRoadmapService(
            CareerPathRepository careerPathRepository,
            RoadmapRepository roadmapRepository,
            RoadmapSkillRepository roadmapSkillRepository,
            RoadmapProjectRepository roadmapProjectRepository,
            RoadmapResourceRepository roadmapResourceRepository,
            UserRepository userRepository,
            StudentRepository studentRepository,
            StudentSkillRepository studentSkillRepository,
            SkillUnlockService skillUnlockService,
            SkillProgressCalculationService progressCalculationService
    ) {
        this.careerPathRepository = careerPathRepository;
        this.roadmapRepository = roadmapRepository;
        this.roadmapSkillRepository = roadmapSkillRepository;
        this.roadmapProjectRepository = roadmapProjectRepository;
        this.roadmapResourceRepository = roadmapResourceRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.skillUnlockService = skillUnlockService;
        this.progressCalculationService = progressCalculationService;
    }

    @Transactional(readOnly = true)
    public List<CareerPathResponse> getActiveCareerPaths() {
        return careerPathRepository.findAll()
                .stream()
                .filter(CareerPath::isActive)
                .map(path -> new CareerPathResponse(
                        path.getId(),
                        path.getName(),
                        path.getDescription()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoadmapResponse> getActiveRoadmaps(Long careerPathId) {
        CareerPath careerPath = careerPathRepository.findById(careerPathId)
                .filter(CareerPath::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Career path not found"));

        return roadmapRepository.findByCareerPathId(careerPath.getId())
                .stream()
                .filter(Roadmap::isActive)
                .map(roadmap -> new RoadmapResponse(
                        roadmap.getId(),
                        careerPath.getId(),
                        roadmap.getName(),
                        roadmap.getDescription(),
                        roadmap.getVersion()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoadmapSkillResponse> getRoadmapSkills(Long roadmapId) {
        Roadmap roadmap = findActiveRoadmap(roadmapId);

        return roadmapSkillRepository
                .findByRoadmapIdOrderBySequenceOrder(roadmap.getId())
                .stream()
                .map(item -> toResponse(
                        item, true, List.of(),
                        "NOT_STARTED", BigDecimal.ZERO,
                        BigDecimal.ZERO, BigDecimal.ZERO))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoadmapSkillResponse> getPersonalizedRoadmapSkills(
            Long roadmapId, String email
    ) {
        Roadmap roadmap = findActiveRoadmap(roadmapId);
        Student student = findStudentByEmail(email);

        if (!roadmap.getCareerPath().getId()
                .equals(student.getCareerPath().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Roadmap not found");
        }

        List<RoadmapSkill> roadmapSkills =
                roadmapSkillRepository.findByRoadmapIdOrderBySequenceOrder(
                        roadmap.getId());

        Map<Long, StudentSkill> manualProgress = new HashMap<>();

        for (StudentSkill progress :
                studentSkillRepository.findByStudentId(student.getId())) {
            manualProgress.put(progress.getSkill().getId(), progress);
        }

        Map<Long, BigDecimal> academicProgress =
                progressCalculationService.getAcademicProgressBySkillId(
                        student.getId(),
                        roadmapSkills.stream()
                                .map(item -> item.getSkill().getId())
                                .toList()
                );

        return roadmapSkills.stream()
                .map(item -> {
                    Long skillId = item.getSkill().getId();
                    StudentSkill manual = manualProgress.get(skillId);

                    BigDecimal manualPercentage = manual == null
                            || manual.getProgressPercentage() == null
                            ? BigDecimal.ZERO
                            : manual.getProgressPercentage();

                    BigDecimal academicPercentage =
                            academicProgress.getOrDefault(
                                    skillId, BigDecimal.ZERO);

                    BigDecimal effectivePercentage =
                            progressCalculationService.getEffectiveProgress(
                                    manualPercentage, academicPercentage);

                    String effectiveStatus =
                            progressCalculationService.getEffectiveStatus(
                                    manual == null ? null : manual.getStatus(),
                                    effectivePercentage);

                    var unlockStatus =
                            skillUnlockService.getSkillUnlockStatus(
                                    email, skillId);

                    return toResponse(
                            item,
                            unlockStatus.unlocked(),
                            unlockStatus.unmetPrerequisites(),
                            effectiveStatus,
                            manualPercentage,
                            academicPercentage,
                            effectivePercentage
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoadmapProjectResponse> getPersonalizedRoadmapProjects(
            Long roadmapId, String email
    ) {
        Roadmap roadmap = findActiveRoadmap(roadmapId);
        Student student = findStudentByEmail(email);

        if (student.getCareerPath() == null
                || !roadmap.getCareerPath().getId()
                .equals(student.getCareerPath().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Roadmap not found");
        }

        return roadmapProjectRepository
                .findByRoadmapIdOrderBySequenceOrderAsc(roadmapId)
                .stream()
                .map(project -> new RoadmapProjectResponse(
                        project.getId(),
                        project.getTitle(),
                        project.getDescription(),
                        project.getStage().name(),
                        project.getSequenceOrder(),
                        project.getExpectedOutcome()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoadmapResourceResponse> getPersonalizedRoadmapResources(
            Long roadmapSkillId, String email
    ) {
        RoadmapSkill roadmapSkill = roadmapSkillRepository.findById(roadmapSkillId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Roadmap skill not found"));

        Roadmap roadmap = findActiveRoadmap(
                roadmapSkill.getRoadmap().getId());
        Student student = findStudentByEmail(email);

        if (student.getCareerPath() == null
                || !roadmap.getCareerPath().getId()
                .equals(student.getCareerPath().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Roadmap skill not found");
        }

        return roadmapResourceRepository
                .findByRoadmapSkillIdOrderBySequenceOrderAsc(roadmapSkillId)
                .stream()
                .map(resource -> new RoadmapResourceResponse(
                        resource.getId(),
                        resource.getTitle(),
                        resource.getUrl(),
                        resource.getResourceType(),
                        resource.getSequenceOrder()
                ))
                .toList();
    }
    private Student findStudentByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user was not found"));

        return studentRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student profile has not been created"));
    }

    private Roadmap findActiveRoadmap(Long roadmapId) {
        return roadmapRepository.findById(roadmapId)
                .filter(Roadmap::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Roadmap not found"));
    }

    private RoadmapSkillResponse toResponse(
            RoadmapSkill item,
            boolean unlocked,
            List<String> unmetPrerequisites,
            String status,
            BigDecimal manualProgress,
            BigDecimal academicProgress,
            BigDecimal overallProgress
    ) {
        return new RoadmapSkillResponse(
                item.getSkill().getId(),
                item.getId(),
                item.getSkill().getName(),
                item.getSkill().getCategory(),
                item.getSkill().getDescription(),
                item.getSequenceOrder(),
                item.getStage().name(),
                item.isCore(),
                unlocked,
                unmetPrerequisites,
                status,
                manualProgress,
                academicProgress,
                overallProgress
        );
    }
}
