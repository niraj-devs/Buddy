package com.buddy.opportunity.service;

import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import com.buddy.development.repository.StudentSkillRepository;
import com.buddy.opportunity.dto.*;
import com.buddy.opportunity.repository.OpportunityRepository;
import com.buddy.opportunity.repository.OpportunitySkillRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class OpportunityRecommendationService {

    private static final int BATCH_SIZE = 100;
    private static final int MAX_RESULTS = 20;

    private static final BigDecimal STRONG_MATCH_THRESHOLD =
            BigDecimal.valueOf(70);

    private final OpportunityService opportunityService;
    private final OpportunityRepository opportunityRepository;
    private final OpportunitySkillRepository opportunitySkillRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final StudentSkillRepository studentSkillRepository;

    public OpportunityRecommendationService(
            OpportunityService opportunityService,
            OpportunityRepository opportunityRepository,
            OpportunitySkillRepository opportunitySkillRepository,
            UserRepository userRepository,
            StudentRepository studentRepository,
            StudentSkillRepository studentSkillRepository
    ) {
        this.opportunityService = opportunityService;
        this.opportunityRepository = opportunityRepository;
        this.opportunitySkillRepository = opportunitySkillRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.studentSkillRepository = studentSkillRepository;
    }

    @Transactional(readOnly = true)
    public OpportunityRecommendationFeedResponse getRecommendations(
            String email
    ) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user was not found"
                ));

        Student student = studentRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student profile has not been created"
                ));

        Set<Long> completedSkillIds = new HashSet<>(
                studentSkillRepository.findCompletedSkillIdsByStudentId(
                        student.getId()
                )
        );

        Comparator<ScoredCandidate> ranking =
                Comparator.comparing(
                        ScoredCandidate::percentage,
                        Comparator.reverseOrder()
                ).thenComparing(
                        result -> result.candidate().title(),
                        String.CASE_INSENSITIVE_ORDER
                );

        Comparator<ScoredCandidate> alternativeRanking =
                Comparator.comparing(
                        ScoredCandidate::eligible,
                        Comparator.reverseOrder()
                ).thenComparing(ranking);

        PriorityQueue<ScoredCandidate> recommendations =
                new PriorityQueue<>(ranking.reversed());

        PriorityQueue<ScoredCandidate> alternatives =
                new PriorityQueue<>(alternativeRanking.reversed());

        LocalDateTime now = LocalDateTime.now();

        int pageNumber = 0;
        Page<OpportunityRecommendationCandidate> page;

        do {
            page = opportunityRepository.findActiveRecommendationCandidates(
                    PageRequest.of(pageNumber++, BATCH_SIZE)
            );

            List<OpportunityRecommendationCandidate> candidates =
                    page.getContent();

            if (candidates.isEmpty()) {
                continue;
            }

            List<Long> ids = candidates.stream()
                    .map(OpportunityRecommendationCandidate::id)
                    .toList();

            Map<Long, List<OpportunityRequiredSkill>> skillsByOpportunity =
                    new HashMap<>();

            for (OpportunityRequiredSkill skill :
                    opportunitySkillRepository
                            .findRequiredSkillsForOpportunities(ids)) {
                skillsByOpportunity
                        .computeIfAbsent(
                                skill.opportunityId(),
                                ignored -> new ArrayList<>()
                        )
                        .add(skill);
            }

            for (OpportunityRecommendationCandidate candidate : candidates) {
                ScoredCandidate result = scoreCandidate(
                        candidate,
                        skillsByOpportunity.getOrDefault(
                                candidate.id(),
                                List.of()
                        ),
                        completedSkillIds,
                        student,
                        now
                );

                if ("RECOMMENDED".equals(result.status())) {
                    addTopResult(recommendations, result, ranking);
                } else {
                    addTopResult(alternatives, result, alternativeRanking);
                }
            }

        } while (page.hasNext());

        List<ScoredCandidate> sortedRecommendations =
                recommendations.stream().sorted(ranking).toList();

        List<ScoredCandidate> sortedAlternatives =
                alternatives.stream().sorted(alternativeRanking).toList();

        Set<Long> finalIds = new LinkedHashSet<>();

        sortedRecommendations.forEach(
                result -> finalIds.add(result.candidate().id())
        );
        sortedAlternatives.forEach(
                result -> finalIds.add(result.candidate().id())
        );

        Map<Long, OpportunityResponse> fullDetails =
                new HashMap<>();

        opportunityService.getActiveOpportunitiesByIds(finalIds)
                .forEach(opportunity ->
                        fullDetails.put(opportunity.id(), opportunity)
                );

        List<OpportunityRecommendationResponse> finalRecommendations =
                sortedRecommendations.stream()
                        .filter(result -> fullDetails.containsKey(
                                result.candidate().id()
                        ))
                        .map(result -> toResponse(
                                result,
                                fullDetails.get(result.candidate().id())
                        ))
                        .toList();

        List<OpportunityRecommendationResponse> finalAlternatives =
                sortedAlternatives.stream()
                        .filter(result -> fullDetails.containsKey(
                                result.candidate().id()
                        ))
                        .map(result -> toResponse(
                                result,
                                fullDetails.get(result.candidate().id())
                        ))
                        .toList();

        return new OpportunityRecommendationFeedResponse(
                finalRecommendations,
                finalAlternatives
        );
    }

    private ScoredCandidate scoreCandidate(
            OpportunityRecommendationCandidate candidate,
            List<OpportunityRequiredSkill> requiredSkills,
            Set<Long> completedSkillIds,
            Student student,
            LocalDateTime now
    ) {
        List<String> eligibilityReasons = new ArrayList<>();

        if (student.getCgpa() == null && candidate.minCgpa() != null) {
            eligibilityReasons.add("Update your CGPA to confirm eligibility");
        } else if (candidate.minCgpa() != null
                && student.getCgpa().compareTo(candidate.minCgpa()) < 0) {
            eligibilityReasons.add(
                    "Your CGPA does not meet the minimum requirement of "
                            + candidate.minCgpa()
            );
        }

        if (student.getGraduationYear() == null
                && candidate.targetGradYear() != null) {
            eligibilityReasons.add(
                    "Update your graduation year to confirm eligibility"
            );
        } else if (candidate.targetGradYear() != null
                && !candidate.targetGradYear().equals(
                        student.getGraduationYear()
                )) {
            eligibilityReasons.add(
                    "This opportunity targets graduation year "
                            + candidate.targetGradYear()
            );
        }

        if (candidate.deadline() != null
                && !candidate.deadline().isAfter(now)) {
            eligibilityReasons.add("The application deadline has passed");
        }

        boolean eligible = eligibilityReasons.isEmpty();

        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();

        for (OpportunityRequiredSkill skill : requiredSkills) {
            if (completedSkillIds.contains(skill.skillId())) {
                matchedSkills.add(skill.skillName());
            } else {
                missingSkills.add(skill.skillName());
            }
        }

        int total = requiredSkills.size();
        int matched = matchedSkills.size();

        BigDecimal percentage = total == 0
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(matched)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(
                                BigDecimal.valueOf(total),
                                2,
                                RoundingMode.HALF_UP
                        );

        boolean hasRequiredSkills = total > 0;

        String status = determineStatus(
                eligible,
                percentage,
                hasRequiredSkills
        );

        List<String> reasons = new ArrayList<>();

        if (!eligible) {
            reasons.add(
                    "Not recommended because eligibility requirements are not met."
            );
            reasons.addAll(eligibilityReasons);
        } else {
            reasons.add("Eligibility requirements are satisfied.");
        }

        if (!hasRequiredSkills) {
            reasons.add(
                    "No required skills are configured; skill-based ranking is unavailable."
            );
        } else {
            reasons.add(
                    "Completed " + matched + " of " + total
                            + " required skills."
            );
            reasons.add("Skill-match percentage: " + percentage + "%.");

            if (!missingSkills.isEmpty()) {
                reasons.add(
                        "Skills to develop: "
                                + String.join(", ", missingSkills) + "."
                );
            }

            if (eligible && percentage.compareTo(
                    STRONG_MATCH_THRESHOLD) >= 0) {
                reasons.add(
                        "Ranked as recommended because eligibility is satisfied and skill match is at least 70%."
                );
            } else if (eligible) {
                reasons.add(
                        "Eligible, but completing more required skills may improve the match."
                );
            }
        }

        return new ScoredCandidate(
                candidate,
                eligible,
                List.copyOf(eligibilityReasons),
                total,
                matched,
                List.copyOf(matchedSkills),
                List.copyOf(missingSkills),
                percentage,
                status,
                List.copyOf(reasons)
        );
    }

    private String determineStatus(
            boolean eligible,
            BigDecimal percentage,
            boolean hasRequiredSkills
    ) {
        if (!hasRequiredSkills) {
            return "INSUFFICIENT_SKILL_DATA";
        }

        if (!eligible) {
            return percentage.compareTo(STRONG_MATCH_THRESHOLD) >= 0
                    ? "SKILL_MATCH_BUT_INELIGIBLE"
                    : "NOT_CURRENTLY_SUITABLE";
        }

        return percentage.compareTo(STRONG_MATCH_THRESHOLD) >= 0
                ? "RECOMMENDED"
                : "ELIGIBLE_NEEDS_SKILLS";
    }

    private void addTopResult(
            PriorityQueue<ScoredCandidate> queue,
            ScoredCandidate candidate,
            Comparator<ScoredCandidate> ranking
    ) {
        if (queue.size() < MAX_RESULTS) {
            queue.add(candidate);
        } else if (ranking.compare(candidate, queue.peek()) < 0) {
            queue.poll();
            queue.add(candidate);
        }
    }

    private OpportunityRecommendationResponse toResponse(
            ScoredCandidate result,
            OpportunityResponse opportunity
    ) {
        return new OpportunityRecommendationResponse(
                opportunity,
                result.eligible(),
                result.eligibilityReasons(),
                result.totalSkills(),
                result.matchedCount(),
                result.matchedSkills(),
                result.missingSkills(),
                result.percentage(),
                result.percentage().setScale(2, RoundingMode.HALF_UP),
                result.status(),
                result.reasons()
        );
    }

    private record ScoredCandidate(
            OpportunityRecommendationCandidate candidate,
            boolean eligible,
            List<String> eligibilityReasons,
            int totalSkills,
            int matchedCount,
            List<String> matchedSkills,
            List<String> missingSkills,
            BigDecimal percentage,
            String status,
            List<String> reasons
    ) {
    }
}
