package com.towson.tasktodo.controller;

import com.towson.tasktodo.dto.TaskRequest;
import com.towson.tasktodo.entity.Task;
import com.towson.tasktodo.service.TaskService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/tasks")
public class TaskController {

    private final TaskService service;

    public TaskController(TaskService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Task create(@Valid @RequestBody TaskRequest request) {
        return service.create(request);
    }

    /**
     * GET /tasks                       all tasks
     * GET /tasks?status=TODO           filter by status (TODO, IN_PROGRESS, COMPLETED)
     * GET /tasks?dueBefore=2026-11-30  due on or before a date (yyyy-MM-dd)
     * GET /tasks?dueAfter=2026-11-01   due on or after a date
     * GET /tasks?overdue=true          past due and not completed
     * Filters can be combined.
     */
    @GetMapping
    public List<Task> getAll(
            @RequestParam(required = false) Task.Status status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueBefore,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueAfter,
            @RequestParam(required = false) Boolean overdue) {
        return service.search(status, dueBefore, dueAfter, overdue);
    }

    @PatchMapping("/{id}/complete")
    public Task complete(@PathVariable Long id) {
        return service.markComplete(id);
    }

    @GetMapping("/{id}")
    public Task getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public Task update(@PathVariable Long id, @Valid @RequestBody TaskRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
