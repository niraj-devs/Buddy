package com.buddy.development.service;

import com.buddy.academic.entity.StudentTopicProgress;
import com.buddy.academic.repository.StudentTopicProgressRepository;
import com.buddy.development.entity.TopicSkillMapping;
import com.buddy.development.repository.TopicSkillMappingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SkillProgressCalculationService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final StudentTopicProgressRepository topicProgressRepository;
    private final TopicSkillMappingRepository topicSkillMappingRepository;

    public SkillProgressCalculationService(
            StudentTopicProgressRepository topicProgressRepository,
            TopicSkillMappingRepository topicSkillMappingRepository
    ) {
        this.topicProgressRepository = topicProgressRepository;
        this.topicSkillMappingRepository = topicSkillMappingRepository;
    }

    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> getAcademicProgressBySkillId(Long studentId) {
        return calculate(
                studentId,
                topicSkillMappingRepository.findAll()
        );
    }

    @Transactional(readOnly = true)
    public Map<Long, BigDecimal> getAcademicProgressBySkillId(
            Long studentId,
            Collection<Long> skillIds
    ) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new HashMap<>();
        }

        return calculate(
                studentId,
                topicSkillMappingRepository.findBySkillIdIn(skillIds)
        );
    }

    private Map<Long, BigDecimal> calculate(
            Long studentId,
            List<TopicSkillMapping> mappings
    ) {
        Map<Long, BigDecimal> topicProgressById = new HashMap<>();

        for (StudentTopicProgress progress :
                topicProgressRepository.findByStudentId(studentId)) {
            topicProgressById.put(
                    progress.getTopic().getId(),
                    progress.getProgressPercentage() == null
                            ? ZERO
                            : progress.getProgressPercentage()
            );
        }

        Map<Long, BigDecimal> academicProgress = new HashMap<>();

        for (TopicSkillMapping mapping : mappings) {
            BigDecimal topicPercentage = topicProgressById.getOrDefault(
                    mapping.getTopic().getId(),
                    ZERO
            );

            BigDecimal contribution = topicPercentage
                    .multiply(mapping.getWeightPercentage())
                    .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);

            academicProgress.merge(
                    mapping.getSkill().getId(),
                    contribution,
                    BigDecimal::add
            );
        }

        academicProgress.replaceAll(
                (id, percentage) -> percentage.min(ONE_HUNDRED)
        );

        return academicProgress;
    }

    public BigDecimal getEffectiveProgress(
            BigDecimal manualProgress,
            BigDecimal academicProgress
    ) {
        BigDecimal manual = manualProgress == null ? ZERO : manualProgress;
        BigDecimal academic = academicProgress == null ? ZERO : academicProgress;

        return manual.max(academic).min(ONE_HUNDRED);
    }

    public String getEffectiveStatus(
            String manualStatus,
            BigDecimal effectiveProgress
    ) {
        if ("COMPLETED".equals(manualStatus)) {
            return "COMPLETED";
        }

        if (effectiveProgress.compareTo(ONE_HUNDRED) >= 0) {
            return "COMPLETED";
        }

        if (effectiveProgress.compareTo(BigDecimal.ZERO) > 0) {
            return "IN_PROGRESS";
        }

        return "NOT_STARTED";
    }
}
