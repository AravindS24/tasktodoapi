package com.towson.tasktodo.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.towson.tasktodo.entity.Task;
import com.towson.tasktodo.exception.TaskNotFoundException;
import com.towson.tasktodo.service.TaskService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Checks the HTTP layer: status codes and error messages the user sees in Postman. */
@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private TaskService service;

    private static Task task(String title, Task.Status status) {
        Task t = new Task();
        t.setTitle(title);
        t.setStatus(status);
        return t;
    }

    @Test
    void post_withBlankTitle_returns400() throws Exception {
        mvc.perform(post("/tasks").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("title is required")));
    }

    @Test
    void get_missingTask_returns404() throws Exception {
        when(service.findById(42L)).thenThrow(new TaskNotFoundException(42L));

        mvc.perform(get("/tasks/42")).andExpect(status().isNotFound());
    }

    @Test
    void patchComplete_returnsCompletedTask() throws Exception {
        when(service.markComplete(1L)).thenReturn(task("Write report", Task.Status.COMPLETED));

        mvc.perform(patch("/tasks/1/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void patchComplete_missingTask_returns404() throws Exception {
        when(service.markComplete(7L)).thenThrow(new TaskNotFoundException(7L));

        mvc.perform(patch("/tasks/7/complete")).andExpect(status().isNotFound());
    }

    @Test
    void getWithStatusFilter_returnsMatches() throws Exception {
        when(service.search(eq(Task.Status.TODO), any(), any(), any()))
                .thenReturn(List.of(task("Open item", Task.Status.TODO)));

        mvc.perform(get("/tasks").param("status", "TODO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Open item"));
    }

    @Test
    void getWithBadStatus_returns400_listingAllowedValues() throws Exception {
        mvc.perform(get("/tasks").param("status", "banana"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("TODO, IN_PROGRESS, COMPLETED")));
    }

    @Test
    void getWithBadDate_returns400() throws Exception {
        mvc.perform(get("/tasks").param("dueBefore", "11/30/2026"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("yyyy-MM-dd")));
    }

    @Test
    void getWithDateFilter_passesParsedDateToService() throws Exception {
        when(service.search(any(), eq(LocalDate.of(2026, 11, 30)), any(), any())).thenReturn(List.of());

        mvc.perform(get("/tasks").param("dueBefore", "2026-11-30")).andExpect(status().isOk());
    }
}
