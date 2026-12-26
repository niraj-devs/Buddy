package com.buddy.development.service;

import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.development.dto.SkillUnlockResponse;
import com.buddy.development.entity.*;
import com.buddy.development.repository.*;
import com.buddy.academic.repository.StudentTopicProgressRepository;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SkillUnlockServiceTest {

    @Mock UserRepository userRepository;
    @Mock StudentRepository studentRepository;
    @Mock SkillPrerequisiteRepository prerequisiteRepository;
    @Mock StudentSkillRepository studentSkillRepository;
    @Mock SkillRepository skillRepository;
    @Mock RoadmapRepository roadmapRepository;
    @Mock RoadmapSkillRepository roadmapSkillRepository;
    @Mock StudentTopicProgressRepository topicProgressRepository;
    @Mock TopicSkillMappingRepository topicSkillMappingRepository;

    @InjectMocks SkillUnlockService skillUnlockService;

    private User user() {
        User user = new User();
        user.setId(1L);
        user.setEmail("student@example.com");
        return user;
    }

    private Student student() {
        Student student = new Student();
        student.setId(1L);
        student.setUser(user());
        return student;
    }

    private Skill skill(Long id, String name) {
        Skill skill = new Skill();
        skill.setId(id);
        skill.setName(name);
        return skill;
    }

    private void stubStudentAndProgress() {
        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(user()));
        when(studentRepository.findByUserId(1L))
                .thenReturn(Optional.of(student()));
        when(studentSkillRepository.findByStudentId(1L))
                .thenReturn(Collections.emptyList());
        when(topicProgressRepository.findByStudentId(1L))
                .thenReturn(Collections.emptyList());
        when(topicSkillMappingRepository.findAll())
                .thenReturn(Collections.emptyList());

    }

    @Test
    void getSkillUnlockStatusShouldReturnUnlockedWhenNoPrerequisites() {
        Skill skill = skill(1L, "Java");
        stubStudentAndProgress();

        when(skillRepository.findById(1L)).thenReturn(Optional.of(skill));
        when(prerequisiteRepository.findBySkillId(1L))
                .thenReturn(Collections.emptyList());

        SkillUnlockResponse response =
                skillUnlockService.getSkillUnlockStatus("student@example.com", 1L);

        assertTrue(response.unlocked());
        assertTrue(response.unmetPrerequisites().isEmpty());
        assertEquals("Java", response.skillName());
    }

    @Test
    void getSkillUnlockStatusShouldReturnLockedWhenPrerequisiteIsIncomplete() {
        Skill skill = skill(1L, "Spring Boot");
        Skill prerequisiteSkill = skill(2L, "Java");

        SkillPrerequisite prerequisite = new SkillPrerequisite();
        prerequisite.setPrerequisiteSkill(prerequisiteSkill);

        stubStudentAndProgress();
        when(skillRepository.findById(1L)).thenReturn(Optional.of(skill));
        when(prerequisiteRepository.findBySkillId(1L))
                .thenReturn(Collections.singletonList(prerequisite));

        SkillUnlockResponse response =
                skillUnlockService.getSkillUnlockStatus("student@example.com", 1L);

        assertFalse(response.unlocked());
        assertTrue(response.unmetPrerequisites().contains("Java"));
    }

    @Test
    void isSkillUnlockedShouldReturnFalseWhenPrerequisiteIsIncomplete() {
        Skill skill = skill(1L, "Spring Boot");
        Skill prerequisiteSkill = skill(2L, "Java");

        SkillPrerequisite prerequisite = new SkillPrerequisite();
        prerequisite.setPrerequisiteSkill(prerequisiteSkill);

        stubStudentAndProgress();
        when(skillRepository.findById(1L)).thenReturn(Optional.of(skill));
        when(prerequisiteRepository.findBySkillId(1L))
                .thenReturn(Collections.singletonList(prerequisite));

        assertFalse(skillUnlockService.isSkillUnlocked("student@example.com", 1L));
    }

    @Test
    void getSkillUnlockStatusShouldUseSelectedRoadmapSequence() {
        CareerPath assignedPath = new CareerPath();
        assignedPath.setId(1L);

        CareerPath selectedPath = new CareerPath();
        selectedPath.setId(2L);

        Student assignedStudent = student();
        assignedStudent.setCareerPath(assignedPath);

        Skill previousSkill = skill(10L, "Python");
        Skill targetSkill = skill(11L, "Django");

        Roadmap roadmap = new Roadmap();
        roadmap.setId(200L);
        roadmap.setCareerPath(selectedPath);
        roadmap.setActive(true);

        RoadmapSkill first = new RoadmapSkill();
        first.setRoadmap(roadmap);
        first.setSkill(previousSkill);
        first.setSequenceOrder(1);

        RoadmapSkill second = new RoadmapSkill();
        second.setRoadmap(roadmap);
        second.setSkill(targetSkill);
        second.setSequenceOrder(2);

        stubStudentAndProgress();

        when(studentRepository.findByUserId(1L))
                .thenReturn(Optional.of(assignedStudent));
        when(roadmapRepository.findById(200L))
                .thenReturn(Optional.of(roadmap));
        when(roadmapSkillRepository.findByRoadmapIdOrderBySequenceOrder(200L))
                .thenReturn(java.util.List.of(first, second));
        when(skillRepository.findById(11L))
                .thenReturn(Optional.of(targetSkill));
        when(prerequisiteRepository.findBySkillId(11L))
                .thenReturn(Collections.emptyList());

        SkillUnlockResponse response =
                skillUnlockService.getSkillUnlockStatus(
                        "student@example.com", 200L, 11L);

        assertFalse(response.unlocked());
        assertTrue(response.unmetPrerequisites().contains("Python"));
    }
    @Test
    void getSkillUnlockStatusShouldReturnNotFoundWhenSkillDoesNotExist() {
        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(user()));
        when(studentRepository.findByUserId(1L))
                .thenReturn(Optional.of(student()));
        when(skillRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> skillUnlockService.getSkillUnlockStatus("student@example.com", 999L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}