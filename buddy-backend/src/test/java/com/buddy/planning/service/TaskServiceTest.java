package com.buddy.planning.service;

import com.buddy.auth.entity.User;
import com.buddy.auth.repository.UserRepository;
import com.buddy.planning.dto.CreateTaskRequest;
import com.buddy.planning.dto.UpdateTaskRequest;
import com.buddy.planning.entity.Goal;
import com.buddy.planning.entity.Milestone;
import com.buddy.planning.entity.Task;
import com.buddy.planning.repository.MilestoneRepository;
import com.buddy.planning.repository.TaskRepository;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock private TaskRepository taskRepository;
    @Mock private MilestoneRepository milestoneRepository;
    @Mock private UserRepository userRepository;
    @Mock private StudentRepository studentRepository;
    @Mock private PlanningProgressService planningProgressService;

    @InjectMocks
    private TaskService taskService;

    private final String email = "test@example.com";
    private User user;
    private Student student;
    private Goal goal;
    private Milestone milestone;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(100L);
        user.setEmail(email);

        student = new Student();
        student.setId(200L);
        student.setUser(user);

        goal = new Goal();
        goal.setId(300L);
        goal.setStudent(student);

        milestone = new Milestone();
        milestone.setId(400L);
        milestone.setGoal(goal);
        milestone.setTitle("Complete DBMS");

    }

    private void stubStudent() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(studentRepository.findByUserId(100L)).thenReturn(Optional.of(student));
    }

    private void stubOwnedMilestone() {
        when(milestoneRepository.findByIdAndGoalStudentId(400L, 200L))
                .thenReturn(Optional.of(milestone));
    }

    private Task existingTask(String status) {
        Task task = new Task();
        task.setId(500L);
        task.setStudent(student);
        task.setMilestone(milestone);
        task.setTitle("Study SQL");
        task.setDescription("Practice queries");
        task.setPriority("MEDIUM");
        task.setDueDate(LocalDate.now().plusDays(2));
        task.setStatus(status);
        return task;
    }

    @Test
    void createTaskShouldSaveAndRecalculateMilestone() {
        stubStudent();
        stubOwnedMilestone();
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task task = inv.getArgument(0);
            task.setId(500L);
            return task;
        });

        var response = taskService.createTask(email, 400L,
                new CreateTaskRequest("  Study SQL  ", "Practice", "high",
                        LocalDate.now().plusDays(2)));

        assertEquals(500L, response.id());
        assertEquals("Study SQL", response.title());
        assertEquals("HIGH", response.priority());
        assertEquals("TODO", response.status());
        assertEquals(400L, response.milestoneId());
        verify(planningProgressService).recalculateMilestone(400L);
    }

    @Test
    void createTaskShouldUseMediumPriorityByDefault() {
        stubStudent();
        stubOwnedMilestone();
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = taskService.createTask(email, 400L,
                new CreateTaskRequest("Study", null, null, null));

        assertEquals("MEDIUM", response.priority());
    }

    @Test
    void createTaskShouldRejectInvalidPriority() {
        stubStudent();
        stubOwnedMilestone();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> taskService.createTask(email, 400L,
                        new CreateTaskRequest("Study", null, "URGENT", null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void createTaskShouldRejectUnownedMilestone() {
        stubStudent();
        when(milestoneRepository.findByIdAndGoalStudentId(400L, 200L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> taskService.createTask(email, 400L,
                        new CreateTaskRequest("Study", null, null, null)));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void createPersonalTaskShouldSaveWithoutMilestone() {
        stubStudent();
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task task = inv.getArgument(0);
            task.setId(501L);
            return task;
        });

        var response = taskService.createPersonalTask(email,
                new CreateTaskRequest("Apply for internship", null, "high", null));

        assertEquals(501L, response.id());
        assertNull(response.milestoneId());
        assertEquals("HIGH", response.priority());
        verify(planningProgressService, never()).recalculateMilestone(any());
    }

    @Test
    void getTasksByMilestoneShouldReturnOnlyCurrentStudentsTasks() {
        stubStudent();
        stubOwnedMilestone();

        Task ownTask = existingTask("TODO");
        Student anotherStudent = new Student();
        anotherStudent.setId(999L);
        Task otherTask = existingTask("TODO");
        otherTask.setStudent(anotherStudent);

        when(taskRepository.findByMilestoneId(400L))
                .thenReturn(List.of(ownTask, otherTask));

        var result = taskService.getTasksByMilestone(email, 400L);

        assertEquals(1, result.size());
        assertEquals(200L, result.get(0).studentId());
    }

    @Test
    void getMyTasksShouldReturnStudentTasks() {
        stubStudent();
        when(taskRepository.findByStudentId(200L))
                .thenReturn(List.of(existingTask("TODO")));

        var result = taskService.getMyTasks(email);

        assertEquals(1, result.size());
        assertEquals("Study SQL", result.get(0).title());
    }

    @Test
    void getTaskShouldReturnOwnedTask() {
        stubStudent();
        when(taskRepository.findByIdAndStudentId(500L, 200L))
                .thenReturn(Optional.of(existingTask("TODO")));

        var response = taskService.getTask(email, 500L);

        assertEquals(500L, response.id());
        assertEquals("Study SQL", response.title());
    }

    @Test
    void getTaskShouldRejectTaskOwnedByAnotherStudent() {
        stubStudent();
        when(taskRepository.findByIdAndStudentId(500L, 200L))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> taskService.getTask(email, 500L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void updateTaskShouldUpdateFieldsAndRecalculateMilestone() {
        stubStudent();
        Task task = existingTask("TODO");
        when(taskRepository.findByIdAndStudentId(500L, 200L))
                .thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = taskService.updateTask(email, 500L,
                new UpdateTaskRequest("  Updated title ", "New description",
                        "high", LocalDate.now().plusDays(5), "IN_PROGRESS"));

        assertEquals("Updated title", response.title());
        assertEquals("New description", response.description());
        assertEquals("IN_PROGRESS", response.status());
        assertEquals("HIGH", response.priority());
        verify(planningProgressService).recalculateMilestone(400L);
    }

    @Test
    void updateTaskShouldSetCompletedAtWhenCompleted() {
        stubStudent();
        Task task = existingTask("IN_PROGRESS");
        when(taskRepository.findByIdAndStudentId(500L, 200L))
                .thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = taskService.updateTask(email, 500L,
                new UpdateTaskRequest(null, null, null, null, "COMPLETED"));

        assertEquals("COMPLETED", response.status());
        assertNotNull(response.completedAt());
    }

    @Test
    void updateTaskShouldPreserveExistingCompletedAt() {
        stubStudent();
        Task task = existingTask("COMPLETED");
        task.setCompletedAt(java.time.LocalDateTime.now().minusDays(1));
        var previous = task.getCompletedAt();

        when(taskRepository.findByIdAndStudentId(500L, 200L))
                .thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        taskService.updateTask(email, 500L,
                new UpdateTaskRequest(null, null, null, null, "COMPLETED"));

        assertEquals(previous, task.getCompletedAt());
    }

    @Test
    void updateTaskShouldClearCompletedAtWhenReopened() {
        stubStudent();
        Task task = existingTask("COMPLETED");
        task.setCompletedAt(java.time.LocalDateTime.now());

        when(taskRepository.findByIdAndStudentId(500L, 200L))
                .thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = taskService.updateTask(email, 500L,
                new UpdateTaskRequest(null, null, null, null, "TODO"));

        assertNull(response.completedAt());
    }

    @Test
    void updateTaskShouldRejectBlankTitle() {
        stubStudent();
        when(taskRepository.findByIdAndStudentId(500L, 200L))
                .thenReturn(Optional.of(existingTask("TODO")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> taskService.updateTask(email, 500L,
                        new UpdateTaskRequest("   ", null, null, null, null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void updateTaskShouldRejectTitleLongerThan200Characters() {
        stubStudent();
        when(taskRepository.findByIdAndStudentId(500L, 200L))
                .thenReturn(Optional.of(existingTask("TODO")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> taskService.updateTask(email, 500L,
                        new UpdateTaskRequest("A".repeat(201), null, null, null, null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void updateTaskShouldRejectInvalidPriority() {
        stubStudent();
        when(taskRepository.findByIdAndStudentId(500L, 200L))
                .thenReturn(Optional.of(existingTask("TODO")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> taskService.updateTask(email, 500L,
                        new UpdateTaskRequest(null, null, null, null, "URGENT")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void updateTaskShouldRejectInvalidStatus() {
        stubStudent();
        when(taskRepository.findByIdAndStudentId(500L, 200L))
                .thenReturn(Optional.of(existingTask("TODO")));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> taskService.updateTask(email, 500L,
                        new UpdateTaskRequest(null, null, null, null, "INVALID")));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void deleteTaskShouldDeleteAndRecalculateMilestone() {
        stubStudent();
        Task task = existingTask("TODO");
        when(taskRepository.findByIdAndStudentId(500L, 200L))
                .thenReturn(Optional.of(task));

        taskService.deleteTask(email, 500L);

        verify(taskRepository).delete(task);
        verify(planningProgressService).recalculateMilestone(400L);
    }

    @Test
    void deletePersonalTaskShouldNotRecalculateMilestone() {
        stubStudent();
        Task task = existingTask("TODO");
        task.setMilestone(null);
        when(taskRepository.findByIdAndStudentId(500L, 200L))
                .thenReturn(Optional.of(task));

        taskService.deleteTask(email, 500L);

        verify(taskRepository).delete(task);
        verify(planningProgressService, never()).recalculateMilestone(any());
    }

    @Test
    void shouldRejectMissingAuthenticatedUser() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> taskService.getMyTasks(email));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void shouldRejectMissingStudentProfile() {
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(studentRepository.findByUserId(100L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> taskService.getMyTasks(email));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
