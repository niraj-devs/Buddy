package com.buddy.development.repository;

import com.buddy.development.entity.RoadmapResource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoadmapResourceRepository extends JpaRepository<RoadmapResource, Long> {

    List<RoadmapResource> findByRoadmapSkillIdOrderBySequenceOrderAsc(Long roadmapSkillId);
}
