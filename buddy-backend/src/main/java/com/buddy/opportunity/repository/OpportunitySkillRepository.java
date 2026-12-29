package com.buddy.opportunity.repository;

import com.buddy.opportunity.dto.OpportunityRequiredSkill;
import com.buddy.opportunity.entity.OpportunitySkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface OpportunitySkillRepository
        extends JpaRepository<OpportunitySkill, Long> {

    List<OpportunitySkill> findByOpportunityId(Long opportunityId);

    List<OpportunitySkill> findBySkillId(Long skillId);

    List<OpportunitySkill> findByOpportunityIdAndRequired(
            Long opportunityId,
            boolean required
    );

    @Query("""
            SELECT new com.buddy.opportunity.dto.OpportunityRequiredSkill(
                os.opportunity.id, os.skill.id, os.skill.name
            )
            FROM OpportunitySkill os
            WHERE os.required = true
              AND os.opportunity.id IN :opportunityIds
            ORDER BY os.opportunity.id ASC, os.id ASC
            """)
    List<OpportunityRequiredSkill> findRequiredSkillsForOpportunities(
            @Param("opportunityIds") Collection<Long> opportunityIds
    );
}
