
package com.example.taskflow.model;

import java.time.LocalDate;

public class Task {

    private Integer id;
    private String title;
    private String description;
    private String priority;
    private String status;
    private LocalDate dueDate;
    private Integer projectId;
    private Integer assignedTo;
    private Integer createdBy;
    private String approvalStatus;
    private Integer approvedBy;

    public Task() {
    }

    public Task(Integer id, String title, String description,
            String priority, String status, LocalDate dueDate) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.status = status;
        this.dueDate = dueDate;
    }

    public Task(Integer id, String title, String description,
            String priority, String status, LocalDate dueDate,
            Integer projectId, Integer assignedTo) {
        this(id, title, description, priority, status, dueDate);
        this.projectId = projectId;
        this.assignedTo = assignedTo;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public Integer getProjectId() { return projectId; }
    public void setProjectId(Integer projectId) { this.projectId = projectId; }

    public Integer getAssignedTo() { return assignedTo; }
    public void setAssignedTo(Integer assignedTo) { this.assignedTo = assignedTo; }

    public Integer getCreatedBy() { return createdBy; }
    public void setCreatedBy(Integer createdBy) { this.createdBy = createdBy; }

    public String getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(String approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    public Integer getApprovedBy() { return approvedBy; }
    public void setApprovedBy(Integer approvedBy) { this.approvedBy = approvedBy; }
}
