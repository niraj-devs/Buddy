package com.buddy.development.service;

import com.buddy.development.dto.AdminSkillEvidenceResponse;
import com.buddy.development.dto.CreateSkillEvidenceRequest;
import com.buddy.development.dto.SkillEvidenceResponse;
import com.buddy.development.entity.Skill;
import com.buddy.development.entity.SkillEvidence;
import com.buddy.development.entity.StudentSkill;
import com.buddy.development.repository.StudentSkillRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.buddy.development.repository.SkillEvidenceRepository;
import com.buddy.development.repository.SkillRepository;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

@Service
public class SkillEvidenceService {

    private static final Set<String> REVIEW_STATUSES =
            Set.of("VERIFIED", "REJECTED");

    private static final Set<String> ALL_STATUSES =
            Set.of("PENDING", "VERIFIED", "REJECTED");

    private final SkillEvidenceRepository evidenceRepository;
    private final SkillRepository skillRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final SkillCompletionSyncService completionSyncService;

    public SkillEvidenceService(
            SkillEvidenceRepository evidenceRepository,
            SkillRepository skillRepository,
            UserRepository userRepository,
            StudentRepository studentRepository,
            StudentSkillRepository studentSkillRepository,
            SkillCompletionSyncService completionSyncService
    ) {
        this.evidenceRepository = evidenceRepository;
        this.skillRepository = skillRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.completionSyncService = completionSyncService;
    }

    @Transactional
    public SkillEvidenceResponse submit(
            String email,
            Long skillId,
            CreateSkillEvidenceRequest request
    ) {
        Student student = findStudent(email);

        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Skill not found"
                ));

        SkillEvidence evidence = new SkillEvidence();
        evidence.setStudent(student);
        evidence.setSkill(skill);
        evidence.setEvidenceType(request.evidenceType());
        evidence.setTitle(request.title().trim());
        evidence.setDescription(request.description());
        evidence.setReferenceUrl(request.referenceUrl());
        evidence.setEvidenceDate(request.evidenceDate());
        evidence.setVerificationStatus("PENDING");

        return toResponse(evidenceRepository.save(evidence));
    }

    @Transactional
    public List<SkillEvidenceResponse> getMyEvidence(String email) {
        Student student = findStudent(email);

        return evidenceRepository.findByStudentId(student.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<SkillEvidenceResponse> getSkillEvidence(
            String email,
            Long skillId
    ) {
        Student student = findStudent(email);

        if (!skillRepository.existsById(skillId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Skill not found"
            );
        }

        return evidenceRepository
                .findByStudentIdAndSkillId(student.getId(), skillId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public List<AdminSkillEvidenceResponse> getAdminEvidence(String status) {
        String filter = status == null || status.isBlank()
                ? "PENDING"
                : status.trim().toUpperCase();

        if (!ALL_STATUSES.contains(filter)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Status must be PENDING, VERIFIED or REJECTED"
            );
        }

        return evidenceRepository
                .findByVerificationStatusOrderByCreatedAtAsc(filter)
                .stream()
                .map(this::toAdminResponse)
                .toList();
    }

    @Transactional
    public AdminSkillEvidenceResponse reviewEvidence(
            Long evidenceId,
            String adminEmail,
            String status,
            String note
    ) {
        String decision = status == null
                ? ""
                : status.trim().toUpperCase();

        if (!REVIEW_STATUSES.contains(decision)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Review status must be VERIFIED or REJECTED"
            );
        }

        SkillEvidence evidence = evidenceRepository.findById(evidenceId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Evidence not found"
                ));

        if (!"PENDING".equals(evidence.getVerificationStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending evidence can be reviewed"
            );
        }

        User admin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Admin user not found"
                ));

        evidence.setVerificationStatus(decision);
        evidence.setReviewedByUserId(admin.getId());
        evidence.setReviewedAt(java.time.LocalDateTime.now());
        evidence.setReviewNote(
                note == null || note.isBlank() ? null : note.trim()
        );

        SkillEvidence reviewedEvidence = evidenceRepository.save(evidence);

        if ("VERIFIED".equals(decision)) {
            completeSkillFromVerifiedEvidence(reviewedEvidence);
        } else {
            completionSyncService.synchronize(
                    reviewedEvidence.getStudent(),
                    reviewedEvidence.getSkill().getId()
            );
        }

        return toAdminResponse(reviewedEvidence);
    }

    private void completeSkillFromVerifiedEvidence(SkillEvidence evidence) {
        StudentSkill progress = studentSkillRepository
                .findByStudentIdAndSkillId(
                        evidence.getStudent().getId(),
                        evidence.getSkill().getId()
                )
                .orElseGet(() -> {
                    StudentSkill newProgress = new StudentSkill();
                    newProgress.setStudent(evidence.getStudent());
                    newProgress.setSkill(evidence.getSkill());
                    newProgress.setStatus("NOT_STARTED");
                    newProgress.setProgressPercentage(BigDecimal.ZERO);
                    return newProgress;
                });

        LocalDateTime now = LocalDateTime.now();

        if (progress.getStartedAt() == null) {
            progress.setStartedAt(now);
        }

        progress.setStatus("COMPLETED");
        progress.setProgressPercentage(new BigDecimal("100.00"));
        progress.setSource("VERIFIED_EVIDENCE");

        if (progress.getAchievedAt() == null) {
            progress.setAchievedAt(now);
        }

        studentSkillRepository.save(progress);
    }

    private Student findStudent(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"
                ));

        return studentRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Student profile not found"
                ));
    }

    private SkillEvidenceResponse toResponse(SkillEvidence evidence) {
        return new SkillEvidenceResponse(
                evidence.getId(),
                evidence.getSkill().getId(),
                evidence.getSkill().getName(),
                evidence.getEvidenceType(),
                evidence.getTitle(),
                evidence.getDescription(),
                evidence.getReferenceUrl(),
                evidence.getEvidenceDate(),
                evidence.getVerificationStatus(),
                evidence.getCreatedAt(),
                evidence.getReviewedAt(),
                evidence.getReviewNote()
        );
    }

    private AdminSkillEvidenceResponse toAdminResponse(
            SkillEvidence evidence
    ) {
        Student student = evidence.getStudent();
        User studentUser = student.getUser();

        String studentName = studentUser.getFirstName()
                + (studentUser.getLastName() == null
                || studentUser.getLastName().isBlank()
                ? ""
                : " " + studentUser.getLastName());

        return new AdminSkillEvidenceResponse(
                evidence.getId(),
                student.getId(),
                studentName,
                studentUser.getEmail(),
                student.getRollNumber(),
                evidence.getSkill().getId(),
                evidence.getSkill().getName(),
                evidence.getEvidenceType(),
                evidence.getTitle(),
                evidence.getDescription(),
                evidence.getReferenceUrl(),
                evidence.getEvidenceDate(),
                evidence.getVerificationStatus(),
                evidence.getCreatedAt(),
                evidence.getReviewedByUserId(),
                evidence.getReviewedAt(),
                evidence.getReviewNote()
        );
    }
}