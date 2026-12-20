package com.buddy.development.service;

import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.development.dto.RoadmapProgressResponse;
import com.buddy.development.dto.StudentSkillResponse;
import com.buddy.development.entity.Roadmap;
import com.buddy.development.entity.RoadmapSkill;
import com.buddy.development.entity.Skill;
import com.buddy.development.entity.StudentSkill;
import com.buddy.development.repository.RoadmapRepository;
import com.buddy.development.repository.RoadmapSkillRepository;
import com.buddy.development.repository.SkillRepository;
import com.buddy.development.repository.StudentSkillRepository;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class StudentSkillService {

    private static final String NOT_STARTED = "NOT_STARTED";
    private static final String COMPLETED = "COMPLETED";

    private final StudentSkillRepository studentSkillRepository;
    private final SkillRepository skillRepository;
    private final RoadmapRepository roadmapRepository;
    private final RoadmapSkillRepository roadmapSkillRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final SkillUnlockService skillUnlockService;
    private final SkillProgressCalculationService progressCalculationService;

    public StudentSkillService(
            StudentSkillRepository studentSkillRepository,
            SkillRepository skillRepository,
            RoadmapRepository roadmapRepository,
            RoadmapSkillRepository roadmapSkillRepository,
            UserRepository userRepository,
            StudentRepository studentRepository,
            SkillUnlockService skillUnlockService,
            SkillProgressCalculationService progressCalculationService
    ) {
        this.studentSkillRepository = studentSkillRepository;
        this.skillRepository = skillRepository;
        this.roadmapRepository = roadmapRepository;
        this.roadmapSkillRepository = roadmapSkillRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.skillUnlockService = skillUnlockService;
        this.progressCalculationService = progressCalculationService;
    }

    @Transactional(readOnly = true)
    public List<StudentSkillResponse> getMySkills(String email) {
        Student student = findStudentByEmail(email);
        Roadmap roadmap = findActiveRoadmapForStudent(student);

        List<RoadmapSkill> roadmapSkills =
                roadmapSkillRepository.findByRoadmapIdOrderBySequenceOrder(
                        roadmap.getId());

        Map<Long, StudentSkill> manualProgress =
                getManualProgressBySkillId(student.getId());

        Map<Long, BigDecimal> academicProgress =
                progressCalculationService.getAcademicProgressBySkillId(
                        student.getId(),
                        roadmapSkills.stream()
                                .map(item -> item.getSkill().getId())
                                .toList()
                );

        return roadmapSkills.stream()
                .map(item -> {
                    Skill skill = item.getSkill();
                    return mapToResponse(
                            skill,
                            manualProgress.get(skill.getId()),
                            academicProgress.get(skill.getId())
                    );
                })
                .toList();
    }

    @Transactional
    public StudentSkillResponse updateProgress(
            String email,
            Long skillId,
            BigDecimal percentage
    ) {
        if (percentage == null
                || percentage.compareTo(BigDecimal.ZERO) < 0
                || percentage.compareTo(new BigDecimal("100")) > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Progress percentage must be between 0 and 100"
            );
        }

        Student student = findStudentByEmail(email);

        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Skill not found"
                ));

        if (!skillUnlockService.isSkillUnlocked(email, skillId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Skill is locked. Complete its prerequisites first."
            );
        }

        BigDecimal academicProgress =
                progressCalculationService.getAcademicProgressBySkillId(
                        student.getId(),
                        Set.of(skillId)
                ).getOrDefault(skillId, BigDecimal.ZERO);

        if (academicProgress.compareTo(new BigDecimal("100")) >= 0
                && percentage.compareTo(new BigDecimal("100")) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Academically completed skill progress cannot be reduced"
            );
        }

        StudentSkill studentSkill = studentSkillRepository
                .findByStudentIdAndSkillId(student.getId(), skillId)
                .orElseGet(() -> {
                    StudentSkill newSkill = new StudentSkill();
                    newSkill.setStudent(student);
                    newSkill.setSkill(skill);
                    newSkill.setStatus(NOT_STARTED);
                    newSkill.setProgressPercentage(BigDecimal.ZERO);
                    newSkill.setSource("SELF_REPORTED");
                    return newSkill;
                });

        if (COMPLETED.equals(studentSkill.getStatus())
                && percentage.compareTo(new BigDecimal("100")) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Completed skill progress cannot be reduced"
            );
        }

        studentSkill.setSource("SELF_REPORTED");

        LocalDateTime now = LocalDateTime.now();

        if (studentSkill.getStartedAt() == null) {
            studentSkill.setStartedAt(now);
        }

        if (percentage.compareTo(new BigDecimal("100")) == 0) {
            studentSkill.setStatus(COMPLETED);
            studentSkill.setProgressPercentage(new BigDecimal("100.00"));

            if (studentSkill.getAchievedAt() == null) {
                studentSkill.setAchievedAt(now);
            }
        } else if (percentage.compareTo(BigDecimal.ZERO) == 0) {
            studentSkill.setStatus(NOT_STARTED);
            studentSkill.setProgressPercentage(BigDecimal.ZERO);
            studentSkill.setAchievedAt(null);
        } else {
            studentSkill.setStatus("IN_PROGRESS");
            studentSkill.setProgressPercentage(percentage);
            studentSkill.setAchievedAt(null);
        }

        StudentSkill saved = studentSkillRepository.save(studentSkill);

        return mapToResponse(saved.getSkill(), saved, academicProgress);
    }

    @Transactional(readOnly = true)
    public RoadmapProgressResponse getRoadmapProgress(
            String email,
            Long roadmapId
    ) {
        Student student = findStudentByEmail(email);

        Roadmap roadmap = roadmapRepository.findById(roadmapId)
                .filter(Roadmap::isActive)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Roadmap not found"
                ));

        if (!roadmap.getCareerPath().getId()
                .equals(student.getCareerPath().getId())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Roadmap not found"
            );
        }

        List<RoadmapSkill> roadmapSkills =
                roadmapSkillRepository
                        .findByRoadmapIdOrderBySequenceOrder(roadmapId);

        Map<Long, StudentSkill> manualProgress =
                getManualProgressBySkillId(student.getId());

        Map<Long, BigDecimal> academicProgress =
                progressCalculationService.getAcademicProgressBySkillId(
                        student.getId(),
                        roadmapSkills.stream()
                                .map(item -> item.getSkill().getId())
                                .toList()
                );

        List<StudentSkillResponse> skillResponses = roadmapSkills.stream()
                .map(item -> {
                    Skill skill = item.getSkill();
                    return mapToResponse(
                            skill,
                            manualProgress.get(skill.getId()),
                            academicProgress.get(skill.getId())
                    );
                })
                .toList();

        int totalSkills = roadmapSkills.size();

        int completedSkills = (int) skillResponses.stream()
                .filter(skill -> COMPLETED.equals(skill.status()))
                .count();

        BigDecimal percentage = totalSkills == 0
                ? new BigDecimal("0.00")
                : BigDecimal.valueOf(completedSkills)
                        .multiply(new BigDecimal("100"))
                        .divide(
                                BigDecimal.valueOf(totalSkills),
                                2,
                                RoundingMode.HALF_UP
                        );

        return new RoadmapProgressResponse(
                roadmap.getId(),
                roadmap.getName(),
                totalSkills,
                completedSkills,
                percentage,
                skillResponses
        );
    }

    private Map<Long, StudentSkill> getManualProgressBySkillId(Long studentId) {
        Map<Long, StudentSkill> result = new HashMap<>();

        for (StudentSkill progress :
                studentSkillRepository.findByStudentId(studentId)) {
            result.put(progress.getSkill().getId(), progress);
        }

        return result;
    }

    private StudentSkillResponse mapToResponse(
            Skill skill,
            StudentSkill manualProgress,
            BigDecimal academicProgress
    ) {
        BigDecimal manualPercentage = manualProgress == null
                ? BigDecimal.ZERO
                : manualProgress.getProgressPercentage();

        BigDecimal effectiveProgress =
                progressCalculationService.getEffectiveProgress(
                        manualPercentage,
                        academicProgress
                );

        String effectiveStatus =
                progressCalculationService.getEffectiveStatus(
                        manualProgress == null ? null : manualProgress.getStatus(),
                        effectiveProgress
                );

        return new StudentSkillResponse(
                skill.getId(),
                skill.getName(),
                skill.getCategory(),
                effectiveStatus,
                effectiveProgress,
                manualProgress == null ? null : manualProgress.getProficiencyLevel(),
                manualProgress == null ? null : manualProgress.getStartedAt(),
                manualProgress == null ? null : manualProgress.getAchievedAt()
        );
    }

    private Roadmap findActiveRoadmapForStudent(Student student) {
        return roadmapRepository.findAll()
                .stream()
                .filter(Roadmap::isActive)
                .filter(candidate -> candidate.getCareerPath().getId()
                        .equals(student.getCareerPath().getId()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No active roadmap found for your career path"
                ));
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
