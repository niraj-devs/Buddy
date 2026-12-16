package com.buddy.student.service;

import com.buddy.academic.entity.*;
import com.buddy.academic.repository.*;
import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.development.entity.CareerPath;
import com.buddy.development.repository.CareerPathRepository;
import com.buddy.student.dto.*;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock StudentRepository studentRepository;
    @Mock UserRepository userRepository;
    @Mock CollegeRepository collegeRepository;
    @Mock BranchRepository branchRepository;
    @Mock SemesterRepository semesterRepository;
    @Mock SectionRepository sectionRepository;
    @Mock CareerPathRepository careerPathRepository;

    @InjectMocks StudentService studentService;

    private User user() {
        User user = new User();
        user.setId(1L);
        user.setEmail("student@example.com");
        user.setFirstName("Test");
        user.setLastName("Student");
        return user;
    }

    private College college() {
        College college = new College();
        college.setId(1L);
        college.setName("Test College");
        college.setCity("City");
        college.setState("State");
        return college;
    }

    private Branch branch(College college) {
        Branch branch = new Branch();
        branch.setId(1L);
        branch.setName("Computer Science");
        branch.setCode("CSE");
        branch.setCollege(college);
        return branch;
    }

    private Semester semester(Branch branch) {
        Semester semester = new Semester();
        semester.setId(1L);
        semester.setSemesterNumber((short) 3);
        semester.setBranch(branch);
        return semester;
    }

    private CareerPath careerPath() {
        CareerPath path = new CareerPath();
        path.setId(1L);
        path.setName("Java Backend Developer");
        path.setActive(true);
        return path;
    }

    private CreateStudentProfileRequest createRequest() {
        return new CreateStudentProfileRequest(
                1L, 1L, 1L, 1L,
                "CS101", new BigDecimal("8.50"),
                (short) 2028, null
        );
    }

    private Student completeStudent() {
        User user = user();
        College college = college();
        Branch branch = branch(college);
        Semester semester = semester(branch);

        Student student = new Student();
        student.setId(1L);
        student.setUser(user);
        student.setCollege(college);
        student.setBranch(branch);
        student.setSemester(semester);
        student.setCareerPath(careerPath());
        student.setRollNumber("CS101");
        student.setCgpa(new BigDecimal("8.50"));
        student.setGraduationYear((short) 2028);
        student.setBio("Student bio");
        return student;
    }

    @Test
    void createMyProfileShouldCreateStudentProfile() {
        User user = user();
        College college = college();
        Branch branch = branch(college);
        Semester semester = semester(branch);
        CareerPath careerPath = careerPath();

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(studentRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(studentRepository.existsByRollNumber("CS101")).thenReturn(false);
        when(collegeRepository.findById(1L)).thenReturn(Optional.of(college));
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(semesterRepository.findById(1L)).thenReturn(Optional.of(semester));
        when(careerPathRepository.findById(1L)).thenReturn(Optional.of(careerPath));
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> {
            Student saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        StudentProfileResponse response =
                studentService.createMyProfile(user.getEmail(), createRequest());

        assertEquals("Test", response.firstName());
        assertEquals("Student", response.lastName());
        assertEquals(user.getEmail(), response.email());
        assertEquals("Test College", response.collegeName());
        assertEquals("Computer Science", response.branchName());
        assertEquals("Java Backend Developer", response.careerPathName());
        verify(studentRepository).save(any(Student.class));
    }

    @Test
    void createMyProfileShouldRejectExistingProfile() {
        User user = user();
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(studentRepository.findByUserId(1L)).thenReturn(Optional.of(new Student()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studentService.createMyProfile(user.getEmail(), createRequest())
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(studentRepository, never()).save(any());
        verifyNoInteractions(collegeRepository, branchRepository, semesterRepository);
    }

    @Test
    void createMyProfileShouldRejectDuplicateRollNumber() {
        User user = user();
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(studentRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(studentRepository.existsByRollNumber("CS101")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studentService.createMyProfile(user.getEmail(), createRequest())
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(studentRepository, never()).save(any());
    }

    @Test
    void createMyProfileShouldRejectBranchFromDifferentCollege() {
        User user = user();
        College college = college();
        College otherCollege = new College();
        otherCollege.setId(2L);
        Branch branch = branch(otherCollege);
        Semester semester = semester(branch);

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(studentRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(studentRepository.existsByRollNumber("CS101")).thenReturn(false);
        when(collegeRepository.findById(1L)).thenReturn(Optional.of(college));
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(semesterRepository.findById(1L)).thenReturn(Optional.of(semester));
        when(careerPathRepository.findById(1L)).thenReturn(Optional.of(careerPath()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studentService.createMyProfile(user.getEmail(), createRequest())
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(studentRepository, never()).save(any());
    }

    @Test
    void createMyProfileShouldRejectInactiveCareerPath() {
        User user = user();
        College college = college();
        Branch branch = branch(college);
        Semester semester = semester(branch);
        CareerPath inactive = careerPath();
        inactive.setActive(false);

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(studentRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(studentRepository.existsByRollNumber("CS101")).thenReturn(false);
        when(collegeRepository.findById(1L)).thenReturn(Optional.of(college));
        when(branchRepository.findById(1L)).thenReturn(Optional.of(branch));
        when(semesterRepository.findById(1L)).thenReturn(Optional.of(semester));
        when(careerPathRepository.findById(1L)).thenReturn(Optional.of(inactive));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studentService.createMyProfile(user.getEmail(), createRequest())
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(studentRepository, never()).save(any());
    }

    @Test
    void getMyProfileShouldReturnProfile() {
        Student student = completeStudent();
        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(student.getUser()));
        when(studentRepository.findByUserId(1L)).thenReturn(Optional.of(student));

        StudentProfileResponse response = studentService.getMyProfile("student@example.com");

        assertEquals("student@example.com", response.email());
        assertEquals(new BigDecimal("8.50"), response.cgpa());
        assertEquals("Test College", response.collegeName());
    }

    @Test
    void getMyProfileShouldRejectMissingUser() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studentService.getMyProfile("missing@example.com")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(studentRepository);
    }

    @Test
    void updateMyProfileShouldUpdateFields() {
        Student student = completeStudent();
        UpdateStudentProfileRequest request = new UpdateStudentProfileRequest(
                "New", "Name", new BigDecimal("9.00"), (short) 2029,
                "Updated bio", null, null, null, null, null
        );

        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(student.getUser()));
        when(studentRepository.findByUserId(1L)).thenReturn(Optional.of(student));

        StudentProfileResponse response =
                studentService.updateMyProfile("student@example.com", request);

        assertEquals("New", response.firstName());
        assertEquals("Name", response.lastName());
        assertEquals("Updated bio", response.bio());
        assertEquals(new BigDecimal("9.00"), response.cgpa());
        assertEquals((short) 2029, response.graduationYear());
    }

    @Test
    void updateMyProfileShouldRejectMissingStudent() {
        User user = user();
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(studentRepository.findByUserId(1L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> studentService.updateMyProfile(user.getEmail(), null)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}