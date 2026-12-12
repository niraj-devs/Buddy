package com.buddy.student.service;

import com.buddy.academic.entity.Branch;
import com.buddy.academic.entity.College;
import com.buddy.academic.entity.Section;
import com.buddy.academic.entity.Semester;
import com.buddy.academic.repository.BranchRepository;
import com.buddy.academic.repository.CollegeRepository;
import com.buddy.academic.repository.SectionRepository;
import com.buddy.academic.repository.SemesterRepository;
import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.development.entity.CareerPath;
import com.buddy.development.repository.CareerPathRepository;
import com.buddy.student.dto.CreateStudentProfileRequest;
import com.buddy.student.dto.StudentProfileResponse;
import com.buddy.student.dto.UpdateStudentProfileRequest;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final CollegeRepository collegeRepository;
    private final BranchRepository branchRepository;
    private final SemesterRepository semesterRepository;
    private final SectionRepository sectionRepository;
    private final CareerPathRepository careerPathRepository;

    public StudentService(
            StudentRepository studentRepository,
            UserRepository userRepository,
            CollegeRepository collegeRepository,
            BranchRepository branchRepository,
            SemesterRepository semesterRepository,
            SectionRepository sectionRepository,
            CareerPathRepository careerPathRepository
    ) {
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.collegeRepository = collegeRepository;
        this.branchRepository = branchRepository;
        this.semesterRepository = semesterRepository;
        this.sectionRepository = sectionRepository;
        this.careerPathRepository = careerPathRepository;
    }

    @Transactional
    public StudentProfileResponse createMyProfile(
            String email,
            CreateStudentProfileRequest request
    ) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user was not found"
                ));

        if (studentRepository.findByUserId(user.getId()).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Student profile already exists"
            );
        }

        String rollNumber = request.rollNumber().trim();

        if (studentRepository.existsByRollNumber(rollNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Roll number is already registered"
            );
        }

        College college = collegeRepository.findById(request.collegeId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "College not found"
                ));

        Branch branch = branchRepository.findById(request.branchId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Branch not found"
                ));

        Semester semester = semesterRepository.findById(request.semesterId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Semester not found"
                ));

        Section section = resolveSection(request.sectionId(), semester);

        CareerPath careerPath = careerPathRepository.findById(
                        request.careerPathId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Career path not found"
                ));

        if (!branch.getCollege().getId().equals(college.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected branch does not belong to the selected college"
            );
        }

        if (!semester.getBranch().getId().equals(branch.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected semester does not belong to the selected branch"
            );
        }

        if (!careerPath.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected career path is inactive"
            );
        }

        Student student = new Student();
        student.setUser(user);
        student.setCollege(college);
        student.setBranch(branch);
        student.setSemester(semester);
        student.setSection(section);
        student.setCareerPath(careerPath);
        student.setRollNumber(rollNumber);
        student.setCgpa(request.cgpa());
        student.setGraduationYear(request.graduationYear());

        Student savedStudent = studentRepository.save(student);

        return mapToResponse(savedStudent);
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getMyProfile(String email) {
        Student student = findStudentByEmail(email);
        return mapToResponse(student);
    }

    @Transactional
    public StudentProfileResponse updateMyProfile(
            String email,
            UpdateStudentProfileRequest request
    ) {
        Student student = findStudentByEmail(email);
        User user = student.getUser();

        if (request.firstName() != null) {
            user.setFirstName(request.firstName().trim());
        }

        if (request.lastName() != null) {
            user.setLastName(request.lastName().trim());
        }

        if (request.sectionId() != null) {
            student.setSection(resolveSection(
                    request.sectionId(),
                    student.getSemester()
            ));
        }

        if (request.cgpa() != null) {
            student.setCgpa(request.cgpa());
        }

        if (request.graduationYear() != null) {
            student.setGraduationYear(request.graduationYear());
        }

        if (request.bio() != null) {
            student.setBio(request.bio().trim());
        }

        if (request.profilePictureUrl() != null) {
            student.setProfilePictureUrl(request.profilePictureUrl().trim());
        }

        if (request.linkedinUrl() != null) {
            student.setLinkedinUrl(request.linkedinUrl().trim());
        }

        if (request.githubUrl() != null) {
            student.setGithubUrl(request.githubUrl().trim());
        }

        if (request.portfolioUrl() != null) {
            student.setPortfolioUrl(request.portfolioUrl().trim());
        }

        return mapToResponse(student);
    }

    private Section resolveSection(Long sectionId, Semester semester) {
        if (sectionId == null) {
            return null;
        }

        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Section not found"
                ));

        if (!section.getSemester().getId().equals(semester.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selected section does not belong to the selected semester"
            );
        }

        return section;
    }

    private Student findStudentByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Authenticated user was not found"
                ));

        return studentRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Student profile has not been created"
                ));
    }

    private StudentProfileResponse mapToResponse(Student student) {
        return new StudentProfileResponse(
                student.getId(),
                student.getUser().getFirstName(),
                student.getUser().getLastName(),
                student.getUser().getEmail(),
                student.getCollege().getName(),
                student.getCollege().getCity(),
                student.getCollege().getState(),
                student.getBranch().getName(),
                student.getBranch().getCode(),
                student.getSemester().getSemesterNumber(),
                student.getCareerPath().getName(),
                student.getRollNumber(),
                student.getCgpa(),
                student.getGraduationYear(),
                student.getBio(),
                student.getProfilePictureUrl(),
                student.getLinkedinUrl(),
                student.getGithubUrl(),
                student.getPortfolioUrl(),
                student.getCreatedAt(),
                student.getUpdatedAt(),
                student.getCollege().getId(),
                student.getBranch().getId(),
                student.getSemester().getId(),
                student.getSection() != null ? student.getSection().getId() : null,
                student.getSection() != null ? student.getSection().getName() : null
        );
    }
}