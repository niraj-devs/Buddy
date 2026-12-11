package com.buddy.development.repository;

import com.buddy.development.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByStudentIdOrderByUpdatedAtDesc(Long studentId);

    Optional<Project> findByIdAndStudentId(Long id, Long studentId);
}