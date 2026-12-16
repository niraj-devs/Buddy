package com.buddy.planning.service;

import com.buddy.academic.entity.Semester;
import com.buddy.academic.entity.Topic;
import com.buddy.academic.entity.Unit;
import com.buddy.academic.entity.Subject;
import com.buddy.academic.entity.StudentTopicProgress;
import com.buddy.academic.repository.TopicRepository;
import com.buddy.academic.repository.StudentTopicProgressRepository;
import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.planning.dto.CreateRevisionRequest;
import com.buddy.planning.entity.Revision;
import com.buddy.planning.repository.RevisionRepository;
import com.buddy.student.entity.Student;
import com.buddy.student.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RevisionServiceTest {

    @Mock private RevisionRepository revisionRepository;
    @Mock private StudentTopicProgressRepository progressRepository;
    @Mock private TopicRepository topicRepository;
    @Mock private UserRepository userRepository;
    @Mock private StudentRepository studentRepository;

    @InjectMocks
    private RevisionService revisionService;

    private User user;
    private Student student;
    private Topic topic;
    private StudentTopicProgress progress;
    private final String email = "test@example.com";

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(100L);
        user.setEmail(email);

        Semester semester = new Semester();
        semester.setId(300L);

        student = new Student();
        student.setId(200L);
        student.setUser(user);
        student.setSemester(semester);

        topic = new Topic();
        topic.setId(400L);
        topic.setTitle("DBMS");

        progress = new StudentTopicProgress();
        progress.setId(600L);
        progress.setStudent(student);
        progress.setTopic(topic);
        progress.setStatus("NOT_STARTED");
    }

    private void stubStudent() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(studentRepository.findByUserId(100L)).thenReturn(Optional.of(student));
    }

    private Revision existingRevision(String status) {
        Revision revision = new Revision();
        revision.setId(700L);
        revision.setStudent(student);
        revision.setTopic(topic);
        revision.setProgress(progress);
        revision.setRevisionNumber(1);
        revision.setScheduledDate(LocalDate.now().plusDays(1));
        revision.setStatus(status);
        revision.setCompletedAt(null);
        return revision;
    }

    @Test
    void scheduleRevisionShouldCreateFirstRevision() {
        stubStudent();
        when(topicRepository.findById(400L)).thenReturn(Optional.of(topic));
        when(topicRepository.existsByIdAndUnitSubjectSemesterId(400L, 300L)).thenReturn(true);
        when(progressRepository.findByStudentIdAndTopicId(200L, 400L)).thenReturn(Optional.of(progress));
        when(revisionRepository.findTopByProgressIdOrderByRevisionNumberDesc(600L)).thenReturn(Optional.empty());
        when(revisionRepository.save(any(Revision.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = revisionService.scheduleRevision(
                email, new CreateRevisionRequest(400L, LocalDate.now().plusDays(2)));

        assertEquals(1, response.revisionNumber());
        assertEquals("SCHEDULED", response.status());
        assertEquals(400L, response.topicId());
        verify(revisionRepository).save(any(Revision.class));
    }

    @Test
    void scheduleRevisionShouldIncrementRevisionNumber() {
        stubStudent();
        when(topicRepository.findById(400L)).thenReturn(Optional.of(topic));
        when(topicRepository.existsByIdAndUnitSubjectSemesterId(400L, 300L)).thenReturn(true);
        when(progressRepository.findByStudentIdAndTopicId(200L, 400L)).thenReturn(Optional.of(progress));

        Revision previous = existingRevision("COMPLETED");
        previous.setRevisionNumber(3);
        when(revisionRepository.findTopByProgressIdOrderByRevisionNumberDesc(600L))
                .thenReturn(Optional.of(previous));
        when(revisionRepository.save(any(Revision.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = revisionService.scheduleRevision(
                email, new CreateRevisionRequest(400L, LocalDate.now().plusDays(2)));

        assertEquals(4, response.revisionNumber());
    }

    @Test
    void scheduleRevisionShouldCreateProgressWhenMissing() {
        stubStudent();
        when(topicRepository.findById(400L)).thenReturn(Optional.of(topic));
        when(topicRepository.existsByIdAndUnitSubjectSemesterId(400L, 300L)).thenReturn(true);
        when(progressRepository.findByStudentIdAndTopicId(200L, 400L)).thenReturn(Optional.empty());
        when(progressRepository.save(any(StudentTopicProgress.class))).thenAnswer(inv -> {
            StudentTopicProgress saved = inv.getArgument(0);
            saved.setId(600L);
            return saved;
        });
        when(revisionRepository.findTopByProgressIdOrderByRevisionNumberDesc(600L)).thenReturn(Optional.empty());
        when(revisionRepository.save(any(Revision.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = revisionService.scheduleRevision(
                email, new CreateRevisionRequest(400L, LocalDate.now().plusDays(2)));

        assertEquals(1, response.revisionNumber());
        verify(progressRepository).save(any(StudentTopicProgress.class));
    }

    @Test
    void scheduleRevisionShouldRejectMissingTopic() {
        stubStudent();
        when(topicRepository.findById(400L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> revisionService.scheduleRevision(email,
                        new CreateRevisionRequest(400L, LocalDate.now().plusDays(2))));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void scheduleRevisionShouldRejectTopicOutsideStudentSemester() {
        stubStudent();
        when(topicRepository.findById(400L)).thenReturn(Optional.of(topic));
        when(topicRepository.existsByIdAndUnitSubjectSemesterId(400L, 300L)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> revisionService.scheduleRevision(email,
                        new CreateRevisionRequest(400L, LocalDate.now().plusDays(2))));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getMyRevisionsShouldReturnStudentRevisions() {
        stubStudent();
        when(revisionRepository.findByStudentId(200L))
                .thenReturn(List.of(existingRevision("SCHEDULED")));

        var result = revisionService.getMyRevisions(email);

        assertEquals(1, result.size());
        assertEquals(700L, result.get(0).id());
        assertEquals("DBMS", result.get(0).topicTitle());
    }

    @Test
    void getTodaysRevisionsShouldUseCurrentDate() {
        stubStudent();
        when(revisionRepository.findByStudentIdAndScheduledDate(200L, LocalDate.now()))
                .thenReturn(List.of(existingRevision("SCHEDULED")));

        var result = revisionService.getTodaysRevisions(email);

        assertEquals(1, result.size());
        verify(revisionRepository).findByStudentIdAndScheduledDate(200L, LocalDate.now());
    }

    @Test
    void getUpcomingRevisionsShouldRequestScheduledRevisionsFromToday() {
        stubStudent();
        when(revisionRepository.findByStudentIdAndStatusAndScheduledDateGreaterThanEqualOrderByScheduledDateAsc(
                200L, "SCHEDULED", LocalDate.now()))
                .thenReturn(List.of(existingRevision("SCHEDULED")));

        var result = revisionService.getUpcomingRevisions(email);

        assertEquals(1, result.size());
        verify(revisionRepository)
                .findByStudentIdAndStatusAndScheduledDateGreaterThanEqualOrderByScheduledDateAsc(
                        200L, "SCHEDULED", LocalDate.now());
    }

    @Test
    void completeRevisionShouldUpdateRevisionAndProgress() {
        stubStudent();
        Revision revision = existingRevision("SCHEDULED");
        when(revisionRepository.findById(700L)).thenReturn(Optional.of(revision));
        when(progressRepository.save(any(StudentTopicProgress.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(revisionRepository.save(any(Revision.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        var response = revisionService.completeRevision(email, 700L);

        assertEquals("COMPLETED", response.status());
        assertNotNull(response.completedAt());
        assertNotNull(progress.getLastRevisedAt());
        verify(progressRepository).save(progress);
        verify(revisionRepository).save(revision);
    }

    @Test
    void markRevisionMissedShouldUpdateStatusAndClearCompletedAt() {
        stubStudent();
        Revision revision = existingRevision("SCHEDULED");
        revision.setCompletedAt(LocalDateTime.now());
        when(revisionRepository.findById(700L)).thenReturn(Optional.of(revision));
        when(revisionRepository.save(any(Revision.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        var response = revisionService.markRevisionMissed(email, 700L);

        assertEquals("MISSED", response.status());
        assertNull(response.completedAt());
        verify(revisionRepository).save(revision);
        verify(progressRepository, never()).save(any());
    }

    @Test
    void completeRevisionShouldRejectNonScheduledRevision() {
        stubStudent();
        when(revisionRepository.findById(700L))
                .thenReturn(Optional.of(existingRevision("COMPLETED")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> revisionService.completeRevision(email, 700L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void markRevisionMissedShouldRejectNonScheduledRevision() {
        stubStudent();
        when(revisionRepository.findById(700L))
                .thenReturn(Optional.of(existingRevision("MISSED")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> revisionService.markRevisionMissed(email, 700L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void revisionLookupShouldRejectMissingRevision() {
        stubStudent();
        when(revisionRepository.findById(700L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> revisionService.completeRevision(email, 700L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void revisionLookupShouldRejectAnotherStudentsRevision() {
        stubStudent();

        Student anotherStudent = new Student();
        anotherStudent.setId(999L);

        Revision revision = existingRevision("SCHEDULED");
        revision.setStudent(anotherStudent);
        when(revisionRepository.findById(700L)).thenReturn(Optional.of(revision));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> revisionService.completeRevision(email, 700L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void shouldRejectMissingAuthenticatedUser() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> revisionService.getMyRevisions(email));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void shouldRejectMissingStudentProfile() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(studentRepository.findByUserId(100L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> revisionService.getMyRevisions(email));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}