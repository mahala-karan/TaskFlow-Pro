
package com.example.taskflow.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.taskflow.model.Task;
import com.example.taskflow.repository.TaskRepository;

@Service
public class TaskService {

    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public int saveTask(Task task) {
        return taskRepository.saveTask(task);
    }

    public List<Task> getAllTasks() {
        return taskRepository.getAllTasks();
    }

    public List<Task> getTasksByAssignedTo(int userId) {
        return taskRepository.getTasksByAssignedTo(userId);
    }

    public Task getTaskById(int id) {
        return taskRepository.getTaskById(id);
    }

    public int updateTask(int id, Task task) {
        return taskRepository.updateTask(id, task);
    }

    public int deleteTask(int id) {
        return taskRepository.deleteTask(id);
    }

    // Admin: view pending approval requests
    public List<Task> getPendingApprovalTasks() {
        return taskRepository.getPendingApprovalTasks();
    }

    // Admin: approve or reject a task
    public int updateApprovalStatus(
            int taskId, String approvalStatus, int adminId) {
        return taskRepository.updateApprovalStatus(
                taskId, approvalStatus, adminId);
    }

    // Admin: assign task to multiple employees
    public void assignTaskToEmployees(
            int taskId, List<Integer> employeeIds) {
        taskRepository.assignTaskToEmployees(taskId, employeeIds);
    }
}
