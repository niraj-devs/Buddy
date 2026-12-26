package com.buddy.development.service;

import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.development.dto.SkillUnlockResponse;
import com.buddy.development.entity.Roadmap;
import com.buddy.development.entity.RoadmapSkill;
import com.buddy.development.entity.Skill;
import com.buddy.development.entity.SkillPrerequisite;
import com.buddy.development.entity.StudentSkill;
import com.buddy.development.repository.RoadmapRepository;
import com.buddy.development.repository.RoadmapSkillRepository;
import com.buddy.development.repository.SkillPrerequisiteRepository;
import com.buddy.development.repository.SkillRepository;
import com.buddy.development.repository.StudentSkillRepository;
import com.buddy.development.repository.TopicSkillMappingRepository;
import com.buddy.academic.repository.StudentTopicProgressRepository;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SkillUnlockService {

    private static final String COMPLETED = "COMPLETED";

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final SkillPrerequisiteRepository prerequisiteRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final SkillRepository skillRepository;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapSkillRepository roadmapSkillRepository;
    private final SkillProgressCalculationService progressCalculationService;

    public SkillUnlockService(
            UserRepository userRepository,
            StudentRepository studentRepository,
            SkillPrerequisiteRepository prerequisiteRepository,
            StudentSkillRepository studentSkillRepository,
            SkillRepository skillRepository,
            RoadmapRepository roadmapRepository,
            RoadmapSkillRepository roadmapSkillRepository,
            StudentTopicProgressRepository topicProgressRepository,
            TopicSkillMappingRepository topicSkillMappingRepository
    ) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.prerequisiteRepository = prerequisiteRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.skillRepository = skillRepository;
        this.roadmapRepository = roadmapRepository;
        this.roadmapSkillRepository = roadmapSkillRepository;
        this.progressCalculationService =
                new SkillProgressCalculationService(
                        topicProgressRepository,
                        topicSkillMappingRepository
                );
    }

    @Transactional(readOnly = true)
    public SkillUnlockResponse getSkillUnlockStatus(
            String email,
            Long skillId
    ) {
        Student student = findStudentByEmail(email);
        return calculateUnlockStatus(
                student, skillId, findAssignedRoadmap(student));
    }

    @Transactional(readOnly = true)
    public SkillUnlockResponse getSkillUnlockStatus(
            String email,
            Long roadmapId,
            Long skillId
    ) {
        Student student = findStudentByEmail(email);
        Roadmap roadmap = roadmapRepository.findById(roadmapId)
                .filter(Roadmap::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Roadmap not found"));

        return calculateUnlockStatus(student, skillId, roadmap);
    }

    @Transactional(readOnly = true)
    public boolean isSkillUnlocked(String email, Long skillId) {
        Student student = findStudentByEmail(email);
        return calculateUnlockStatus(
                student, skillId, findAssignedRoadmap(student)).unlocked();
    }

    private SkillUnlockResponse calculateUnlockStatus(
            Student student,
            Long skillId,
            Roadmap roadmap
    ) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Skill not found"
                ));

        Map<Long, StudentSkill> manualProgress =
                getProgressBySkillId(student.getId());

        Map<Long, BigDecimal> academicProgress =
                progressCalculationService.getAcademicProgressBySkillId(
                        student.getId()
                );

        List<String> unmetPrerequisites = new ArrayList<>();

        List<SkillPrerequisite> prerequisites =
                prerequisiteRepository.findBySkillId(skillId);

        for (SkillPrerequisite prerequisite : prerequisites) {
            Skill prerequisiteSkill = prerequisite.getPrerequisiteSkill();
            Long prerequisiteId = prerequisiteSkill.getId();

            if (!isSkillCompleted(
                    prerequisiteId, manualProgress, academicProgress)) {
                unmetPrerequisites.add(prerequisiteSkill.getName());
            }
        }

        if (roadmap != null) {
            List<RoadmapSkill> roadmapSkills =
                    roadmapSkillRepository
                            .findByRoadmapIdOrderBySequenceOrder(roadmap.getId());

            for (int i = 0; i < roadmapSkills.size(); i++) {
                RoadmapSkill current = roadmapSkills.get(i);

                if (!current.getSkill().getId().equals(skillId)) {
                    continue;
                }

                if (i > 0) {
                    Skill previousSkill = roadmapSkills.get(i - 1).getSkill();

                    if (!isSkillCompleted(
                            previousSkill.getId(),
                            manualProgress,
                            academicProgress
                    ) && !unmetPrerequisites.contains(previousSkill.getName())) {
                        unmetPrerequisites.add(previousSkill.getName());
                    }
                }

                break;
            }
        }

        return new SkillUnlockResponse(
                skill.getId(),
                skill.getName(),
                unmetPrerequisites.isEmpty(),
                unmetPrerequisites
        );
    }

    private Roadmap findAssignedRoadmap(Student student) {
        if (student.getCareerPath() == null) {
            return null;
        }

        return roadmapRepository.findAll()
                .stream()
                .filter(Roadmap::isActive)
                .filter(candidate -> candidate.getCareerPath() != null
                        && candidate.getCareerPath().getId()
                        .equals(student.getCareerPath().getId()))
                .findFirst()
                .orElse(null);
    }

    private boolean isSkillCompleted(
            Long skillId,
            Map<Long, StudentSkill> manualProgress,
            Map<Long, BigDecimal> academicProgress
    ) {
        StudentSkill manual = manualProgress.get(skillId);

        BigDecimal manualPercentage = manual == null
                ? BigDecimal.ZERO
                : manual.getProgressPercentage();

        BigDecimal effectiveProgress =
                progressCalculationService.getEffectiveProgress(
                        manualPercentage,
                        academicProgress.get(skillId)
                );

        String effectiveStatus =
                progressCalculationService.getEffectiveStatus(
                        manual == null ? null : manual.getStatus(),
                        effectiveProgress
                );

        return COMPLETED.equals(effectiveStatus);
    }

    private Map<Long, StudentSkill> getProgressBySkillId(Long studentId) {
        Map<Long, StudentSkill> result = new HashMap<>();

        for (StudentSkill progress :
                studentSkillRepository.findByStudentId(studentId)) {
            result.put(progress.getSkill().getId(), progress);
        }

        return result;
    }

    private Student findStudentByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user was not found"
                ));

        return studentRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student profile has not been created"
                ));
    }
}
