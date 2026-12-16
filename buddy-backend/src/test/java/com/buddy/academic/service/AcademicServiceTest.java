package com.buddy.academic.service;

import com.buddy.academic.entity.College;
import com.buddy.academic.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AcademicServiceTest {

    @Mock CollegeRepository collegeRepository;
    @Mock BranchRepository branchRepository;
    @Mock SemesterRepository semesterRepository;
    @Mock SubjectRepository subjectRepository;
    @Mock UnitRepository unitRepository;
    @Mock TopicRepository topicRepository;
    @Mock TopicResourceRepository topicResourceRepository;

    @InjectMocks AcademicService academicService;

    @Test
    void getCollegesReturnsEmptyList() {
        when(collegeRepository.findAll()).thenReturn(Collections.emptyList());
        assertTrue(academicService.getColleges().isEmpty());
    }

    @Test
    void getCollegesReturnsMappedResults() {
        College college = new College();
        college.setId(1L);
        college.setName("Test College");
        college.setCity("City");
        college.setState("State");

        when(collegeRepository.findAll()).thenReturn(java.util.List.of(college));

        var result = academicService.getColleges();

        assertEquals(1, result.size());
        assertEquals("Test College", result.get(0).name());
    }

    @Test
    void getBranchesRejectsUnknownCollege() {
        when(collegeRepository.existsById(99L)).thenReturn(false);
        assertThrows(ResponseStatusException.class,
                () -> academicService.getBranchesByCollege(99L));
        verifyNoInteractions(branchRepository);
    }

    @Test
    void getSemestersRejectsUnknownBranch() {
        when(branchRepository.existsById(99L)).thenReturn(false);
        assertThrows(ResponseStatusException.class,
                () -> academicService.getSemestersByBranch(99L));
        verifyNoInteractions(semesterRepository);
    }

    @Test
    void getSubjectsRejectsUnknownSemester() {
        when(semesterRepository.existsById(99L)).thenReturn(false);
        assertThrows(ResponseStatusException.class,
                () -> academicService.getSubjectsBySemester(99L));
        verifyNoInteractions(subjectRepository);
    }

    @Test
    void getUnitsRejectsUnknownSubject() {
        when(subjectRepository.existsById(99L)).thenReturn(false);
        assertThrows(ResponseStatusException.class,
                () -> academicService.getUnitsBySubject(99L));
        verifyNoInteractions(unitRepository);
    }

    @Test
    void getTopicsRejectsUnknownUnit() {
        when(unitRepository.existsById(99L)).thenReturn(false);
        assertThrows(ResponseStatusException.class,
                () -> academicService.getTopicsByUnit(99L));
        verifyNoInteractions(topicRepository);
    }

    @Test
    void getPrerequisitesRejectsUnknownTopic() {
        when(topicRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class,
                () -> academicService.getPrerequisitesByTopic(99L));
    }

    @Test
    void getResourcesRejectsUnknownTopic() {
        when(topicRepository.existsById(99L)).thenReturn(false);
        assertThrows(ResponseStatusException.class,
                () -> academicService.getResourcesByTopic(99L));
        verifyNoInteractions(topicResourceRepository);
    }
}