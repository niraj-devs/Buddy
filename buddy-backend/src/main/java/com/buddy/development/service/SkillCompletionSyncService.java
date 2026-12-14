package com.buddy.development.service;

import com.buddy.academic.entity.StudentTopicProgress;
import com.buddy.academic.repository.StudentTopicProgressRepository;
import com.buddy.development.entity.StudentSkill;
import com.buddy.development.repository.SkillEvidenceRepository;
import com.buddy.development.repository.StudentSkillRepository;
import com.buddy.development.repository.TopicSkillMappingRepository;
import com.buddy.student.entity.Student;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

@Service
public class SkillCompletionSyncService {

    private static final String VERIFIED_EVIDENCE = "VERIFIED_EVIDENCE";
    private static final String COMPLETED = "COMPLETED";

    private final SkillEvidenceRepository evidenceRepository;
    private final StudentSkillRepository studentSkillRepository;
    private final StudentTopicProgressRepository topicProgressRepository;
    private final TopicSkillMappingRepository mappingRepository;

    public SkillCompletionSyncService(
            SkillEvidenceRepository evidenceRepository,
            StudentSkillRepository studentSkillRepository,
            StudentTopicProgressRepository topicProgressRepository,
            TopicSkillMappingRepository mappingRepository
    ) {
        this.evidenceRepository = evidenceRepository;
        this.studentSkillRepository = studentSkillRepository;
        this.topicProgressRepository = topicProgressRepository;
        this.mappingRepository = mappingRepository;
    }

    @Transactional
    public void synchronize(Student student, Long skillId) {
        StudentSkill progress = studentSkillRepository
                .findByStudentIdAndSkillId(student.getId(), skillId)
                .orElse(null);

        if (progress == null
                || !VERIFIED_EVIDENCE.equals(progress.getSource())
                || !COMPLETED.equals(progress.getStatus())) {
            return;
        }

        boolean hasVerifiedEvidence = evidenceRepository
                .findByStudentIdAndSkillId(student.getId(), skillId)
                .stream()
                .anyMatch(evidence ->
                        "VERIFIED".equals(evidence.getVerificationStatus()));

        if (hasVerifiedEvidence || hasFullAcademicProgress(student.getId(), skillId)) {
            return;
        }

        progress.setStatus("NOT_STARTED");
        progress.setProgressPercentage(BigDecimal.ZERO);
        progress.setAchievedAt(null);

        studentSkillRepository.save(progress);
    }

    private boolean hasFullAcademicProgress(Long studentId, Long skillId) {
        Map<Long, BigDecimal> topicProgress = new HashMap<>();

        for (StudentTopicProgress progress :
                topicProgressRepository.findByStudentId(studentId)) {
            topicProgress.put(
                    progress.getTopic().getId(),
                    progress.getProgressPercentage() == null
                            ? BigDecimal.ZERO
                            : progress.getProgressPercentage()
            );
        }

        BigDecimal total = BigDecimal.ZERO;

        for (var mapping : mappingRepository.findBySkillId(skillId)) {
            BigDecimal percentage = topicProgress.getOrDefault(
                    mapping.getTopic().getId(),
                    BigDecimal.ZERO
            );

            total = total.add(
                    percentage.multiply(mapping.getWeightPercentage())
                            .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP)
            );
        }

        return total.compareTo(new BigDecimal("100")) >= 0;
    }
}
