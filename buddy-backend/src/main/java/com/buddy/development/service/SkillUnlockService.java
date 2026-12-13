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
import com.buddy.academic.entity.StudentTopicProgress;
import com.buddy.academic.repository.StudentTopicProgressRepository;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
    private final StudentTopicProgressRepository topicProgressRepository;
    private final TopicSkillMappingRepository topicSkillMappingRepository;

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
        this.topicProgressRepository = topicProgressRepository;
        this.topicSkillMappingRepository = topicSkillMappingRepository;
    }

    @Transactional(readOnly = true)
    public SkillUnlockResponse getSkillUnlockStatus(
            String email,
            Long skillId
    ) {
        Student student = findStudentByEmail(email);
        return calculateUnlockStatus(student, skillId);
    }

    @Transactional(readOnly = true)
    public boolean isSkillUnlocked(String email, Long skillId) {
        Student student = findStudentByEmail(email);
        return calculateUnlockStatus(student, skillId).unlocked();
    }

    private SkillUnlockResponse calculateUnlockStatus(
            Student student,
            Long skillId
    ) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Skill not found"
                ));

        Map<Long, StudentSkill> progressBySkillId =
                getProgressBySkillId(student.getId());

        Map<Long, java.math.BigDecimal> academicProgressBySkillId =
                getAcademicProgressBySkillId(student.getId());

        List<String> unmetPrerequisites = new ArrayList<>();

        // Check explicitly configured prerequisites.
        List<SkillPrerequisite> prerequisites =
                prerequisiteRepository.findBySkillId(skillId);

        for (SkillPrerequisite prerequisite : prerequisites) {
            Long prerequisiteId =
                    prerequisite.getPrerequisiteSkill().getId();

            StudentSkill progress = progressBySkillId.get(prerequisiteId);

            if (!isSkillCompleted(
                    prerequisiteId,
                    progressBySkillId,
                    academicProgressBySkillId
            )) {
                unmetPrerequisites.add(
                        prerequisite.getPrerequisiteSkill().getName()
                );
            }
        }

        // Also enforce sequential progression in the student's active roadmap.
        Roadmap roadmap = roadmapRepository.findAll()
                .stream()
                .filter(Roadmap::isActive)
                .filter(candidate -> candidate.getCareerPath().getId()
                        .equals(student.getCareerPath().getId()))
                .findFirst()
                .orElse(null);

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
                    StudentSkill previousProgress =
                            progressBySkillId.get(previousSkill.getId());

                    if (!isSkillCompleted(
                            previousSkill.getId(),
                            progressBySkillId,
                            academicProgressBySkillId
                    )) {
                        if (!unmetPrerequisites.contains(previousSkill.getName())) {
                            unmetPrerequisites.add(previousSkill.getName());
                        }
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

    private boolean isSkillCompleted(
            Long skillId,
            Map<Long, StudentSkill> progressBySkillId,
            Map<Long, java.math.BigDecimal> academicProgressBySkillId
    ) {
        StudentSkill progress = progressBySkillId.get(skillId);

        if (progress != null && COMPLETED.equals(progress.getStatus())) {
            return true;
        }

        return academicProgressBySkillId
                .getOrDefault(skillId, java.math.BigDecimal.ZERO)
                .compareTo(new java.math.BigDecimal("100")) >= 0;
    }

    private Map<Long, java.math.BigDecimal> getAcademicProgressBySkillId(
            Long studentId
    ) {
        Map<Long, java.math.BigDecimal> topicProgressById = new HashMap<>();

        for (StudentTopicProgress progress :
                topicProgressRepository.findByStudentId(studentId)) {
            topicProgressById.put(
                    progress.getTopic().getId(),
                    progress.getProgressPercentage() == null
                            ? java.math.BigDecimal.ZERO
                            : progress.getProgressPercentage()
            );
        }

        Map<Long, java.math.BigDecimal> academicProgress = new HashMap<>();

        for (var mapping : topicSkillMappingRepository.findAll()) {
            java.math.BigDecimal topicPercentage = topicProgressById.getOrDefault(
                    mapping.getTopic().getId(),
                    java.math.BigDecimal.ZERO
            );

            java.math.BigDecimal contribution = topicPercentage
                    .multiply(mapping.getWeightPercentage())
                    .divide(
                            new java.math.BigDecimal("100"),
                            2,
                            java.math.RoundingMode.HALF_UP
                    );

            academicProgress.merge(
                    mapping.getSkill().getId(),
                    contribution,
                    java.math.BigDecimal::add
            );
        }

        academicProgress.replaceAll(
                (id, percentage) -> percentage.min(
                        new java.math.BigDecimal("100")
                )
        );

        return academicProgress;
    }

    private Map<Long, StudentSkill> getProgressBySkillId(Long studentId) {
        Map<Long, StudentSkill> progressBySkillId = new HashMap<>();

        for (StudentSkill progress :
                studentSkillRepository.findByStudentId(studentId)) {
            progressBySkillId.put(
                    progress.getSkill().getId(),
                    progress
            );
        }

        return progressBySkillId;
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
