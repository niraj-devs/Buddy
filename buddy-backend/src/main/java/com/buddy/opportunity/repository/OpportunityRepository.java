package com.buddy.opportunity.repository;

import com.buddy.opportunity.entity.Opportunity;
import com.buddy.opportunity.dto.OpportunitySummaryResponse;
import com.buddy.opportunity.dto.OpportunityRecommendationCandidate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Collection;

public interface OpportunityRepository
        extends JpaRepository<Opportunity, Long> {

    List<Opportunity> findByActiveTrue();

    @Query("""
            SELECT o
            FROM Opportunity o
            WHERE :search IS NULL
               OR LOWER(o.title) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(o.organization) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(o.opportunityType) LIKE LOWER(CONCAT('%', :search, '%'))
            """)
    Page<Opportunity> searchAdminOpportunities(
            @Param("search") String search,
            Pageable pageable
    );

    List<Opportunity> findByOpportunityTypeAndActiveTrue(
            String opportunityType
    );

    List<Opportunity> findByOrganizationContainingIgnoreCase(
            String organization
    );

    boolean existsBySourceAndSourceId(String source, String sourceId);

    List<Opportunity> findBySource(String source);

    List<Opportunity> findBySourceAndActiveTrue(String source);

    List<Opportunity> findBySourceAndSourceId(String source, String sourceId);
    @Modifying
    @Query("""
            UPDATE Opportunity o
            SET o.active = false
            WHERE o.source = :source
              AND o.active = true
              AND o.deadline IS NOT NULL
              AND o.deadline < :now
            """)
    int deactivateExpiredBySource(
            @Param("source") String source,
            @Param("now") LocalDateTime now
    );

    @Query(
            value = """
                    SELECT new com.buddy.opportunity.dto.OpportunitySummaryResponse(
                        o.id, o.title, o.organization, o.opportunityType,
                        o.location, o.workMode, o.deadline, o.source
                    )
                    FROM Opportunity o
                    WHERE o.active = true
                      AND (:type IS NULL OR o.opportunityType = :type)
                      AND (:location IS NULL OR LOWER(o.location) LIKE LOWER(CONCAT('%', :location, '%')))
                      AND (:workMode IS NULL OR o.workMode = :workMode)
                      AND (:source IS NULL OR o.source = :source)
                      AND (:deadlineFrom IS NULL OR o.deadline >= :deadlineFrom)
                      AND (:deadlineTo IS NULL OR o.deadline <= :deadlineTo)
                      AND (:skillId IS NULL OR EXISTS (
                          SELECT os.id FROM OpportunitySkill os
                          WHERE os.opportunity.id = o.id
                            AND os.skill.id = :skillId
                            AND os.required = true
                      ))
                    ORDER BY o.deadline ASC, o.createdAt DESC, o.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(o)
                    FROM Opportunity o
                    WHERE o.active = true
                      AND (:type IS NULL OR o.opportunityType = :type)
                      AND (:location IS NULL OR LOWER(o.location) LIKE LOWER(CONCAT('%', :location, '%')))
                      AND (:workMode IS NULL OR o.workMode = :workMode)
                      AND (:source IS NULL OR o.source = :source)
                      AND (:deadlineFrom IS NULL OR o.deadline >= :deadlineFrom)
                      AND (:deadlineTo IS NULL OR o.deadline <= :deadlineTo)
                      AND (:skillId IS NULL OR EXISTS (
                          SELECT os.id FROM OpportunitySkill os
                          WHERE os.opportunity.id = o.id
                            AND os.skill.id = :skillId
                            AND os.required = true
                      ))
                    """
    )
    Page<OpportunitySummaryResponse> searchActiveOpportunitySummaries(
            @Param("type") String type,
            @Param("location") String location,
            @Param("workMode") String workMode,
            @Param("source") String source,
            @Param("deadlineFrom") LocalDateTime deadlineFrom,
            @Param("deadlineTo") LocalDateTime deadlineTo,
            @Param("skillId") Long skillId,
            Pageable pageable
    );
    @Query("""
            SELECT o
            FROM Opportunity o
            WHERE o.active = true
              AND (:type IS NULL OR o.opportunityType = :type)
              AND (
                    :location IS NULL
                    OR LOWER(o.location) LIKE
                       LOWER(CONCAT('%', :location, '%'))
                  )
              AND (:workMode IS NULL OR o.workMode = :workMode)
              AND (:deadlineFrom IS NULL OR o.deadline >= :deadlineFrom)
              AND (:deadlineTo IS NULL OR o.deadline <= :deadlineTo)
              AND (
                    :skillId IS NULL
                    OR EXISTS (
                        SELECT os.id
                        FROM OpportunitySkill os
                        WHERE os.opportunity.id = o.id
                          AND os.skill.id = :skillId
                          AND os.required = true
                    )
                  )
            ORDER BY o.deadline ASC, o.createdAt DESC
            """)
    List<Opportunity> searchActiveOpportunities(
            @Param("type") String type,
            @Param("location") String location,
            @Param("workMode") String workMode,
            @Param("deadlineFrom") LocalDateTime deadlineFrom,
            @Param("deadlineTo") LocalDateTime deadlineTo,
            @Param("skillId") Long skillId
    );

    @Query(
            value = """
                    SELECT new com.buddy.opportunity.dto.OpportunityRecommendationCandidate(
                        o.id, o.title, o.minCgpa, o.targetGradYear, o.deadline
                    )
                    FROM Opportunity o
                    WHERE o.active = true
                    ORDER BY o.id ASC
                    """,
            countQuery = """
                    SELECT COUNT(o)
                    FROM Opportunity o
                    WHERE o.active = true
                    """
    )
    Page<OpportunityRecommendationCandidate> findActiveRecommendationCandidates(
            Pageable pageable
    );

    List<Opportunity> findByIdInAndActiveTrue(Collection<Long> ids);
}