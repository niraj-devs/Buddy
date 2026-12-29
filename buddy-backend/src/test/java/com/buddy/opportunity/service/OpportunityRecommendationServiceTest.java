package com.buddy.opportunity.service;

import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.development.repository.StudentSkillRepository;
import com.buddy.opportunity.dto.OpportunityRecommendationCandidate;
import com.buddy.opportunity.dto.OpportunityRecommendationFeedResponse;
import com.buddy.opportunity.dto.OpportunityRequiredSkill;
import com.buddy.opportunity.dto.OpportunityResponse;
import com.buddy.opportunity.repository.OpportunityRepository;
import com.buddy.opportunity.repository.OpportunitySkillRepository;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OpportunityRecommendationServiceTest {

    private OpportunityService opportunityService;
    private OpportunityRepository opportunityRepository;
    private OpportunitySkillRepository opportunitySkillRepository;
    private UserRepository userRepository;
    private StudentRepository studentRepository;
    private StudentSkillRepository studentSkillRepository;
    private OpportunityRecommendationService recommendationService;

    private Student student;

    @BeforeEach
    void setUp() {
        opportunityService = mock(OpportunityService.class);
        opportunityRepository = mock(OpportunityRepository.class);
        opportunitySkillRepository = mock(OpportunitySkillRepository.class);
        userRepository = mock(UserRepository.class);
        studentRepository = mock(StudentRepository.class);
        studentSkillRepository = mock(StudentSkillRepository.class);

        User user = mock(User.class);
        when(user.getId()).thenReturn(10L);
        when(userRepository.findByEmail("student@buddy.com"))
                .thenReturn(Optional.of(user));

        student = mock(Student.class);
        when(student.getId()).thenReturn(20L);
        when(student.getCgpa()).thenReturn(new BigDecimal("8.5"));
        when(student.getGraduationYear()).thenReturn((short) 2028);
        when(studentRepository.findByUserId(10L))
                .thenReturn(Optional.of(student));

        recommendationService = new OpportunityRecommendationService(
                opportunityService,
                opportunityRepository,
                opportunitySkillRepository,
                userRepository,
                studentRepository,
                studentSkillRepository
        );
    }

    @Test
    void eligibleOpportunityWithExactlySeventyPercentMatchShouldBeRecommended() {
        OpportunityResponse opportunity = opportunity(1L, "Java Internship");
        configureOpportunity(opportunity, 10, 7, false);

        OpportunityRecommendationFeedResponse feed =
                recommendationService.getRecommendations("student@buddy.com");

        assertEquals(1, feed.recommendations().size());
        assertTrue(feed.alternatives().isEmpty());
        assertEquals("RECOMMENDED",
                feed.recommendations().getFirst().recommendationStatus());
        assertEquals(new BigDecimal("70.00"),
                feed.recommendations().getFirst().recommendationScore());
    }

    @Test
    void eligibleOpportunityBelowSeventyPercentShouldBeAnAlternative() {
        OpportunityResponse opportunity = opportunity(2L, "Spring Internship");
        configureOpportunity(opportunity, 5, 3, false);

        OpportunityRecommendationFeedResponse feed =
                recommendationService.getRecommendations("student@buddy.com");

        assertTrue(feed.recommendations().isEmpty());
        assertEquals(1, feed.alternatives().size());
        assertEquals("ELIGIBLE_NEEDS_SKILLS",
                feed.alternatives().getFirst().recommendationStatus());
    }

    @Test
    void ineligibleOpportunityShouldNeverBeRecommendedEvenWithStrongSkillMatch() {
        OpportunityResponse opportunity = opportunity(3L, "Backend Internship");
        configureOpportunity(opportunity, 10, 9, true);

        OpportunityRecommendationFeedResponse feed =
                recommendationService.getRecommendations("student@buddy.com");

        assertTrue(feed.recommendations().isEmpty());
        assertEquals(1, feed.alternatives().size());
        assertFalse(feed.alternatives().getFirst().eligible());
        assertEquals("SKILL_MATCH_BUT_INELIGIBLE",
                feed.alternatives().getFirst().recommendationStatus());
    }

    @Test
    void opportunityWithoutRequiredSkillsShouldBeAnAlternative() {
        OpportunityResponse opportunity = opportunity(4L, "General Internship");
        configureOpportunity(opportunity, 0, 0, false);

        OpportunityRecommendationFeedResponse feed =
                recommendationService.getRecommendations("student@buddy.com");

        assertTrue(feed.recommendations().isEmpty());
        assertEquals(1, feed.alternatives().size());
        assertEquals("INSUFFICIENT_SKILL_DATA",
                feed.alternatives().getFirst().recommendationStatus());
    }

    private void configureOpportunity(
            OpportunityResponse opportunity,
            int totalSkills,
            int matchedSkills,
            boolean ineligible
    ) {
        BigDecimal minCgpa = ineligible ? new BigDecimal("9.0") : null;

        OpportunityRecommendationCandidate candidate =
                new OpportunityRecommendationCandidate(
                        opportunity.id(),
                        opportunity.title(),
                        minCgpa,
                        null,
                        null
                );

        Pageable pageable = PageRequest.of(0, 100);
        when(opportunityRepository.findActiveRecommendationCandidates(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(candidate), pageable, 1));

        List<OpportunityRequiredSkill> requiredSkills = IntStream.range(0, totalSkills)
                .mapToObj(index -> new OpportunityRequiredSkill(
                        opportunity.id(),
                        (long) index + 1,
                        "Skill" + index
                ))
                .toList();

        when(opportunitySkillRepository.findRequiredSkillsForOpportunities(anyCollection()))
                .thenReturn(requiredSkills);

        List<Long> completedSkillIds = IntStream.range(0, matchedSkills)
                .mapToObj(index -> (long) index + 1)
                .toList();

        when(studentSkillRepository.findCompletedSkillIdsByStudentId(20L))
                .thenReturn(completedSkillIds);

        when(opportunityService.getActiveOpportunitiesByIds(anyCollection()))
                .thenReturn(List.of(opportunity));
    }

    private OpportunityResponse opportunity(Long id, String title) {
        return new OpportunityResponse(
                id,
                title,
                "Buddy Test Organization",
                "Test opportunity",
                "INTERNSHIP",
                "Remote",
                "REMOTE",
                null,
                null,
                "https://example.com/apply",
                null,
                true,
                null,
                null,
                null,
                null,
                null
        );
    }
}