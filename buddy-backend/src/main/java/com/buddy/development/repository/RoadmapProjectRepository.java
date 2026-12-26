package com.buddy.development.repository;

import com.buddy.development.entity.RoadmapProject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoadmapProjectRepository extends JpaRepository<RoadmapProject, Long> {

    List<RoadmapProject> findByRoadmapIdOrderBySequenceOrderAsc(Long roadmapId);
}
