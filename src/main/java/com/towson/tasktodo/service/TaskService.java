package com.towson.tasktodo.service;

import com.towson.tasktodo.dto.TaskRequest;
import com.towson.tasktodo.entity.Task;
import com.towson.tasktodo.exception.InvalidFilterException;
import com.towson.tasktodo.exception.TaskNotFoundException;
import com.towson.tasktodo.repository.TaskRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class TaskService {

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    public Task create(TaskRequest request) {
        Task task = new Task();
        apply(task, request);
        return repository.save(task);
    }

    public List<Task> findAll() {
        return repository.findAll();
    }

    /**
     * Filtered list. Every filter is optional and they combine with AND.
     * status: only tasks with this status. dueBefore / dueAfter: due date range (inclusive).
     * overdue=true: due date is in the past and the task is not COMPLETED.
     * Results come back in id order, the same as the plain list.
     */
    public List<Task> search(Task.Status status, LocalDate dueBefore, LocalDate dueAfter, Boolean overdue) {
        if (dueBefore != null && dueAfter != null && dueAfter.isAfter(dueBefore)) {
            throw new InvalidFilterException("dueAfter (" + dueAfter + ") cannot be later than dueBefore (" + dueBefore + ")");
        }
        List<Specification<Task>> parts = new ArrayList<>();
        if (status != null) {
            parts.add((root, q, cb) -> cb.equal(root.get("status"), status));
        }
        if (dueBefore != null) {
            parts.add((root, q, cb) -> cb.lessThanOrEqualTo(root.<LocalDate>get("dueDate"), dueBefore));
        }
        if (dueAfter != null) {
            parts.add((root, q, cb) -> cb.greaterThanOrEqualTo(root.<LocalDate>get("dueDate"), dueAfter));
        }
        if (Boolean.TRUE.equals(overdue)) {
            LocalDate today = LocalDate.now();
            parts.add((root, q, cb) -> cb.and(
                    cb.lessThan(root.<LocalDate>get("dueDate"), today),
                    cb.notEqual(root.get("status"), Task.Status.COMPLETED)));
        }
        Specification<Task> spec = Specification.where(null);
        for (Specification<Task> part : parts) {
            spec = spec.and(part);
        }
        return repository.findAll(spec, Sort.by("id").ascending());
    }

    /** Marks a task COMPLETED. Safe to call twice: a completed task stays completed. */
    public Task markComplete(Long id) {
        Task task = findById(id);
        if (task.getStatus() != Task.Status.COMPLETED) {
            task.setStatus(Task.Status.COMPLETED);
            task = repository.save(task);
        }
        return task;
    }

    public Task findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
    }

    public Task update(Long id, TaskRequest request) {
        Task task = findById(id);
        apply(task, request);
        return repository.save(task);
    }

    public void delete(Long id) {
        Task task = findById(id);
        repository.delete(task);
    }

    private void apply(Task task, TaskRequest request) {
        task.setTitle(request.getTitle().trim());
        task.setDescription(request.getDescription() == null || request.getDescription().isBlank()
                ? null : request.getDescription().trim());
        task.setStatus(request.getStatus() != null ? request.getStatus() : Task.Status.TODO);
        task.setDueDate(request.getDueDate());
    }
}
