package com.buddy.development.service;

import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.development.dto.*;
import com.buddy.development.entity.Project;
import com.buddy.development.entity.Skill;
import com.buddy.development.entity.SkillEvidence;
import com.buddy.development.repository.ProjectRepository;
import com.buddy.development.repository.SkillEvidenceRepository;
import com.buddy.development.repository.SkillRepository;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final SkillRepository skillRepository;
    private final SkillEvidenceRepository evidenceRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final SkillCompletionSyncService completionSyncService;

    public ProjectService(
            ProjectRepository projectRepository,
            SkillRepository skillRepository,
            SkillEvidenceRepository evidenceRepository,
            UserRepository userRepository,
            StudentRepository studentRepository,
            SkillCompletionSyncService completionSyncService
    ) {
        this.projectRepository = projectRepository;
        this.skillRepository = skillRepository;
        this.evidenceRepository = evidenceRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.completionSyncService = completionSyncService;
    }

    @Transactional
    public ProjectResponse create(String email, CreateProjectRequest request) {
        Student student = findStudent(email);
        validateDates(request.startDate(), request.endDate());

        Project project = new Project();
        project.setStudent(student);
        applyRequest(project, request.title(), request.description(),
                request.repositoryUrl(), request.liveDemoUrl(),
                request.startDate(), request.endDate(), request.status());

        project = projectRepository.save(project);

        synchronizeSkills(
                project,
                student,
                request.skillIds()
        );

        return toResponse(project, student.getId());
    }

    @Transactional
    public List<ProjectResponse> getMyProjects(String email) {
        Student student = findStudent(email);

        return projectRepository
                .findByStudentIdOrderByUpdatedAtDesc(student.getId())
                .stream()
                .map(project -> toResponse(project, student.getId()))
                .toList();
    }

    @Transactional
    public ProjectResponse getProject(String email, Long projectId) {
        Student student = findStudent(email);
        Project project = findOwnedProject(projectId, student.getId());

        return toResponse(project, student.getId());
    }

    @Transactional
    public ProjectResponse update(
            String email,
            Long projectId,
            UpdateProjectRequest request
    ) {
        Student student = findStudent(email);
        Project project = findOwnedProject(projectId, student.getId());

        validateDates(request.startDate(), request.endDate());

        applyRequest(project, request.title(), request.description(),
                request.repositoryUrl(), request.liveDemoUrl(),
                request.startDate(), request.endDate(), request.status());

        project = projectRepository.save(project);

        synchronizeSkills(
                project,
                student,
                request.skillIds()
        );

        return toResponse(project, student.getId());
    }

    @Transactional
    public void delete(String email, Long projectId) {
        Student student = findStudent(email);
        Project project = findOwnedProject(projectId, student.getId());

        List<Long> affectedSkillIds = evidenceRepository
                .findByProjectIdAndStudentId(project.getId(), student.getId())
                .stream()
                .map(evidence -> evidence.getSkill().getId())
                .distinct()
                .toList();

        evidenceRepository.deleteByProjectIdAndStudentId(
                project.getId(),
                student.getId()
        );

        projectRepository.delete(project);

        affectedSkillIds.forEach(skillId ->
                completionSyncService.synchronize(student, skillId)
        );
    }

    private void synchronizeSkills(
            Project project,
            Student student,
            List<Long> requestedSkillIds
    ) {
        List<Long> skillIds = requestedSkillIds == null
                ? List.of()
                : requestedSkillIds;

        if (skillIds.stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Skill IDs cannot contain null values"
            );
        }

        if (new HashSet<>(skillIds).size() != skillIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate skill IDs are not allowed"
            );
        }

        List<Skill> skills = skillRepository.findAllById(skillIds);

        if (skills.size() != skillIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "One or more skills do not exist"
            );
        }

        Map<Long, Skill> requestedSkills = skills.stream()
                .collect(Collectors.toMap(Skill::getId, Function.identity()));

        List<SkillEvidence> existingEvidence =
                evidenceRepository.findByProjectIdAndStudentId(
                        project.getId(),
                        student.getId()
                );

        Map<Long, SkillEvidence> existingBySkill = existingEvidence.stream()
                .collect(Collectors.toMap(
                        evidence -> evidence.getSkill().getId(),
                        Function.identity()
                ));

        Set<Long> affectedSkillIds = new HashSet<>();

        List<SkillEvidence> evidenceToDelete = existingEvidence.stream()
                .filter(evidence ->
                        !requestedSkills.containsKey(evidence.getSkill().getId()))
                .toList();

        for (SkillEvidence evidence : evidenceToDelete) {
            affectedSkillIds.add(evidence.getSkill().getId());
        }

        evidenceRepository.deleteAll(evidenceToDelete);

        List<SkillEvidence> evidenceToSave = new ArrayList<>();

        for (Skill skill : skills) {
            SkillEvidence evidence = existingBySkill.get(skill.getId());

            String referenceUrl = project.getRepositoryUrl() != null
                    ? project.getRepositoryUrl()
                    : project.getLiveDemoUrl();

            if (evidence == null) {
                evidence = new SkillEvidence();
                evidence.setStudent(student);
                evidence.setSkill(skill);
                evidence.setProject(project);
                evidence.setEvidenceType("PROJECT");
                evidence.setVerificationStatus("PENDING");
            } else {
                boolean evidenceChanged =
                        !Objects.equals(evidence.getTitle(), project.getTitle())
                        || !Objects.equals(evidence.getDescription(), project.getDescription())
                        || !Objects.equals(evidence.getReferenceUrl(), referenceUrl)
                        || !Objects.equals(evidence.getEvidenceDate(), project.getEndDate());

                if (evidenceChanged) {
                    if ("VERIFIED".equals(evidence.getVerificationStatus())) {
                        affectedSkillIds.add(skill.getId());
                    }

                    evidence.setVerificationStatus("PENDING");
                    evidence.setReviewedByUserId(null);
                    evidence.setReviewedAt(null);
                    evidence.setReviewNote(null);
                }
            }

            evidence.setTitle(project.getTitle());
            evidence.setDescription(project.getDescription());
            evidence.setReferenceUrl(referenceUrl);
            evidence.setEvidenceDate(project.getEndDate());

            evidenceToSave.add(evidence);
        }

        evidenceRepository.saveAll(evidenceToSave);

        affectedSkillIds.forEach(skillId ->
                completionSyncService.synchronize(student, skillId)
        );
    }
private void applyRequest(
            Project project,
            String title,
            String description,
            String repositoryUrl,
            String liveDemoUrl,
            LocalDate startDate,
            LocalDate endDate,
            String status
    ) {
        project.setTitle(title.trim());
        project.setDescription(description);
        project.setRepositoryUrl(repositoryUrl);
        project.setLiveDemoUrl(liveDemoUrl);
        project.setStartDate(startDate);
        project.setEndDate(endDate);
        project.setStatus(status == null ? "IN_PROGRESS" : status);
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Project end date cannot be before its start date"
            );
        }
    }

    private Student findStudent(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));

        return studentRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student profile not found"
                ));
    }

    private Project findOwnedProject(Long projectId, Long studentId) {
        return projectRepository.findByIdAndStudentId(projectId, studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));
    }

    private ProjectResponse toResponse(Project project, Long studentId) {
        List<ProjectSkillResponse> skills =
                evidenceRepository.findByProjectIdAndStudentId(
                        project.getId(),
                        studentId
                ).stream()
                .map(evidence -> new ProjectSkillResponse(
                        evidence.getSkill().getId(),
                        evidence.getSkill().getName(),
                        evidence.getId(),
                        evidence.getVerificationStatus()
                ))
                .toList();

        return new ProjectResponse(
                project.getId(),
                project.getTitle(),
                project.getDescription(),
                project.getRepositoryUrl(),
                project.getLiveDemoUrl(),
                project.getStartDate(),
                project.getEndDate(),
                project.getStatus(),
                skills,
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}