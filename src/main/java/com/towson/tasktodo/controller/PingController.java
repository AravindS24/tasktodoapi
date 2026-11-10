package com.towson.tasktodo.controller;

import com.towson.tasktodo.repository.TaskRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Temporary smoke-test endpoint for verifying the dev environment only.
 * Delete this class once the real TaskController (POST/GET/PUT/PATCH/DELETE
 * /tasks) is built in Sprint 1.
 */
@RestController
public class PingController {

    private final TaskRepository taskRepository;

    public PingController(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @GetMapping("/ping")
    public Map<String, Object> ping() {
        long taskCount = taskRepository.count();
        return Map.of(
                "status", "UP",
                "message", "Spring Boot is running and connected to MySQL",
                "taskCountInDb", taskCount
        );
    }
}
