package com.towson.tasktodo.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.towson.tasktodo.dto.TaskRequest;
import com.towson.tasktodo.entity.Task;
import com.towson.tasktodo.exception.InvalidFilterException;
import com.towson.tasktodo.exception.TaskNotFoundException;
import com.towson.tasktodo.repository.TaskRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TaskServiceTest {

    private TaskRepository repository;
    private TaskService service;

    @BeforeEach
    void setUp() {
        repository = mock(TaskRepository.class);
        when(repository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));
        service = new TaskService(repository);
    }

    @Test
    void create_trimsTitle_andDefaultsStatusToTodo() {
        TaskRequest request = new TaskRequest();
        request.setTitle("  Buy milk  ");

        Task task = service.create(request);

        assertEquals("Buy milk", task.getTitle());
        assertEquals(Task.Status.TODO, task.getStatus());
        assertNull(task.getDescription());
    }

    @Test
    void findById_missing_throwsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class, () -> service.findById(99L));
    }

    @Test
    void markComplete_setsStatusCompleted_andSaves() {
        Task task = new Task();
        task.setStatus(Task.Status.IN_PROGRESS);
        when(repository.findById(1L)).thenReturn(Optional.of(task));

        Task result = service.markComplete(1L);

        assertEquals(Task.Status.COMPLETED, result.getStatus());
        verify(repository).save(task);
    }

    @Test
    void markComplete_onAlreadyCompleted_doesNotSaveAgain() {
        Task task = new Task();
        task.setStatus(Task.Status.COMPLETED);
        when(repository.findById(1L)).thenReturn(Optional.of(task));

        service.markComplete(1L);

        verify(repository, never()).save(any(Task.class));
    }

    @Test
    void markComplete_missing_throwsNotFound() {
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class, () -> service.markComplete(5L));
    }

    @Test
    void search_withContradictingDates_throwsInvalidFilter() {
        assertThrows(InvalidFilterException.class, () -> service.search(
                null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 1), null));
    }
}
