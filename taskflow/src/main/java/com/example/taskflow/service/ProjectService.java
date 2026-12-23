
package com.example.taskflow.service;

import java.util.List;

import com.example.taskflow.model.Project;
import com.example.taskflow.repository.ProjectRepository;

import org.springframework.stereotype.Service;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    public int createProject(Project project) {
        return projectRepository.saveProject(project);
    }

    public List<Project> getAllProjects() {
        return projectRepository.getAllProjects();
    }

    public Project getProjectById(int id) {
        return projectRepository.getProjectById(id);
    }

    public int updateProject(Project project) {
        return projectRepository.updateProject(project);
    }

    public int deleteProject(int id) {
        return projectRepository.deleteProject(id);
    }
}
