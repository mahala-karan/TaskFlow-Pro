
package com.example.taskflow.controller;

import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import com.example.taskflow.model.Task;
import com.example.taskflow.model.User;
import com.example.taskflow.repository.UserRepository;
import com.example.taskflow.service.TaskService;

@RestController
@RequestMapping("/api/tasks")
@CrossOrigin(origins = "*")
public class TaskController {

    private final TaskService taskService;
    private final UserRepository userRepository;

    public TaskController(TaskService taskService,
                          UserRepository userRepository) {
        this.taskService = taskService;
        this.userRepository = userRepository;
    }

    private User getCurrentUser(JwtAuthenticationToken authentication) {
        String email = authentication.getToken().getSubject();
        return userRepository.findByEmail(email);
    }

    private boolean isAdmin(User user) {
        return user != null && "ADMIN".equals(user.getRole());
    }

    // Get tasks visible to the logged-in user
    @GetMapping
    public ResponseEntity<List<Task>> getAllTasks(
            JwtAuthenticationToken authentication) {

        User user = getCurrentUser(authentication);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (isAdmin(user)) {
            return ResponseEntity.ok(taskService.getAllTasks());
        }

        List<Task> visibleTasks = taskService.getAllTasks()
                .stream()
                .filter(task ->
                        Objects.equals(task.getCreatedBy(), user.getId())
                        || Objects.equals(task.getAssignedTo(), user.getId())
                        || taskService.getTasksByAssignedTo(user.getId())
                                .stream()
                                .anyMatch(t -> t.getId().equals(task.getId())))
                .toList();

        return ResponseEntity.ok(visibleTasks);
    }

    // Get task by ID
    @GetMapping("/{id}")
    public ResponseEntity<Task> getTaskById(
            @PathVariable int id,
            JwtAuthenticationToken authentication) {

        User user = getCurrentUser(authentication);
        Task task = taskService.getTaskById(id);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (task == null) {
            return ResponseEntity.notFound().build();
        }

        boolean assigned = taskService.getTasksByAssignedTo(user.getId())
                .stream()
                .anyMatch(t -> t.getId().equals(id));

        if (!isAdmin(user)
                && !Objects.equals(task.getCreatedBy(), user.getId())
                && !assigned) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(task);
    }

    // Employee submits task for approval; admin-created tasks are approved
    @PostMapping
    public ResponseEntity<String> createTask(
            @RequestBody Task task,
            JwtAuthenticationToken authentication) {

        User user = getCurrentUser(authentication);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("User not found");
        }

        task.setCreatedBy(user.getId());
        task.setApprovedBy(null);

        if (isAdmin(user)) {
            task.setApprovalStatus("APPROVED");
        } else {
            task.setApprovalStatus("PENDING");
            task.setAssignedTo(null);
        }

        taskService.saveTask(task);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(isAdmin(user)
                        ? "Task created successfully"
                        : "Task submitted for admin approval");
    }

    // Admin views pending approval requests
    @GetMapping("/pending-approval")
    public ResponseEntity<?> getPendingApprovalTasks(
            JwtAuthenticationToken authentication) {

        User user = getCurrentUser(authentication);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (!isAdmin(user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Only admins can view approval requests");
        }

        return ResponseEntity.ok(taskService.getPendingApprovalTasks());
    }

    // Admin approves or rejects a task
    @PutMapping("/{id}/approval")
    public ResponseEntity<String> updateApproval(
            @PathVariable int id,
            @RequestParam String decision,
            JwtAuthenticationToken authentication) {

        User user = getCurrentUser(authentication);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("User not found");
        }

        if (!isAdmin(user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Only admins can approve or reject tasks");
        }

        if (!decision.equalsIgnoreCase("APPROVED")
                && !decision.equalsIgnoreCase("REJECTED")) {
            return ResponseEntity.badRequest()
                    .body("Decision must be APPROVED or REJECTED");
        }

        Task task = taskService.getTaskById(id);

        if (task == null) {
            return ResponseEntity.notFound().build();
        }

        if (!"PENDING".equals(task.getApprovalStatus())) {
            return ResponseEntity.badRequest()
                    .body("This task has already been reviewed");
        }

        taskService.updateApprovalStatus(
                id, decision.toUpperCase(), user.getId());

        return ResponseEntity.ok("Task " + decision.toLowerCase()
                + " successfully");
    }

    // Admin assigns an approved task to selected employees
    @PostMapping("/{id}/assign")
    public ResponseEntity<String> assignTask(
            @PathVariable int id,
            @RequestBody List<Integer> employeeIds,
            JwtAuthenticationToken authentication) {

        User user = getCurrentUser(authentication);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("User not found");
        }

        if (!isAdmin(user)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("Only admins can assign tasks");
        }

        Task task = taskService.getTaskById(id);

        if (task == null) {
            return ResponseEntity.notFound().build();
        }

        if (!"APPROVED".equals(task.getApprovalStatus())) {
            return ResponseEntity.badRequest()
                    .body("Approve the task before assigning it");
        }

        if (employeeIds == null || employeeIds.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("Select at least one employee");
        }

        taskService.assignTaskToEmployees(id, employeeIds);

        return ResponseEntity.ok("Task assigned successfully");
    }

    // Update task details
    @PutMapping("/{id}")
    public ResponseEntity<String> updateTask(
            @PathVariable int id,
            @RequestBody Task task,
            JwtAuthenticationToken authentication) {

        User user = getCurrentUser(authentication);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("User not found");
        }

        Task existingTask = taskService.getTaskById(id);

        if (existingTask == null) {
            return ResponseEntity.notFound().build();
        }

        boolean assigned = taskService.getTasksByAssignedTo(user.getId())
                .stream()
                .anyMatch(t -> t.getId().equals(id));

        if (!isAdmin(user) && !assigned) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You cannot update this task");
        }

        if (!isAdmin(user)) {
            task.setAssignedTo(user.getId());
            task.setCreatedBy(existingTask.getCreatedBy());
            task.setApprovalStatus(existingTask.getApprovalStatus());
            task.setApprovedBy(existingTask.getApprovedBy());
        }

        int result = taskService.updateTask(id, task);

        return result == 0
                ? ResponseEntity.notFound().build()
                : ResponseEntity.ok("Task updated successfully");
    }

    // Delete task
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteTask(
            @PathVariable int id,
            JwtAuthenticationToken authentication) {

        User user = getCurrentUser(authentication);

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("User not found");
        }

        Task existingTask = taskService.getTaskById(id);

        if (existingTask == null) {
            return ResponseEntity.notFound().build();
        }

        boolean assigned = taskService.getTasksByAssignedTo(user.getId())
                .stream()
                .anyMatch(t -> t.getId().equals(id));

        if (!isAdmin(user) && !assigned) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You cannot delete this task");
        }

        taskService.deleteTask(id);

        return ResponseEntity.ok("Task deleted successfully");
    }
}
