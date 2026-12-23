
package com.example.taskflow.controller;

import java.util.List;

import com.example.taskflow.model.Project;
import com.example.taskflow.model.User;
import com.example.taskflow.service.ProjectService;
import com.example.taskflow.service.UserService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects")
@CrossOrigin(origins = "*")
public class ProjectController {

    private final ProjectService projectService;
    private final UserService userService;

    public ProjectController(ProjectService projectService,
                             UserService userService) {
        this.projectService = projectService;
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<?> createProject(
            @RequestBody Project project,
            @AuthenticationPrincipal Jwt jwt) {

        User user = userService.findByEmail(jwt.getSubject());

        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("User not found");
        }

        project.setCreatedBy(user.getId());
        projectService.createProject(project);

        return ResponseEntity.ok("Project created successfully");
    }

    @GetMapping
    public List<Project> getAllProjects() {
        return projectService.getAllProjects();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getProjectById(@PathVariable int id) {

        Project project = projectService.getProjectById(id);

        if (project == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(project);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateProject(
            @PathVariable int id,
            @RequestBody Project project,
            @AuthenticationPrincipal Jwt jwt) {

        Project existing = projectService.getProjectById(id);

        if (existing == null) {
            return ResponseEntity.notFound().build();
        }

        User user = userService.findByEmail(jwt.getSubject());

        if (user == null ||
                !existing.getCreatedBy().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You cannot update this project");
        }

        project.setId(id);
        project.setCreatedBy(existing.getCreatedBy());
        projectService.updateProject(project);

        return ResponseEntity.ok("Project updated successfully");
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProject(
            @PathVariable int id,
            @AuthenticationPrincipal Jwt jwt) {

        Project existing = projectService.getProjectById(id);

        if (existing == null) {
            return ResponseEntity.notFound().build();
        }

        User user = userService.findByEmail(jwt.getSubject());

        if (user == null ||
                !existing.getCreatedBy().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("You cannot delete this project");
        }

        projectService.deleteProject(id);

        return ResponseEntity.ok("Project deleted successfully");
    }
}
