
package com.example.taskflow.repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import com.example.taskflow.model.Task;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TaskRepository {

    private final JdbcTemplate jdbcTemplate;

    public TaskRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // Map database row to Task object
    private Task mapTask(ResultSet rs, int rowNum) throws SQLException {

        Task task = new Task(
                rs.getInt("id"),
                rs.getString("title"),
                rs.getString("description"),
                rs.getString("priority"),
                rs.getString("status"),
                rs.getDate("due_date") == null
                        ? null
                        : rs.getDate("due_date").toLocalDate(),
                rs.getObject("project_id", Integer.class),
                rs.getObject("assigned_to", Integer.class)
        );

        task.setCreatedBy(rs.getObject("created_by", Integer.class));
        task.setApprovalStatus(rs.getString("approval_status"));
        task.setApprovedBy(rs.getObject("approved_by", Integer.class));

        return task;
    }

    // Create task
    public int saveTask(Task task) {

        String sql = """
                INSERT INTO tasks
                (title, description, priority, status, due_date,
                 project_id, assigned_to, created_by,
                 approval_status, approved_by)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        return jdbcTemplate.update(
                sql,
                task.getTitle(),
                task.getDescription(),
                task.getPriority(),
                task.getStatus(),
                task.getDueDate() == null
                        ? null : Date.valueOf(task.getDueDate()),
                task.getProjectId(),
                task.getAssignedTo(),
                task.getCreatedBy(),
                task.getApprovalStatus(),
                task.getApprovedBy()
        );
    }

    // Get all tasks
    public List<Task> getAllTasks() {

        String sql = "SELECT * FROM tasks ORDER BY id DESC";

        return jdbcTemplate.query(sql, this::mapTask);
    }

    // Get tasks assigned to a specific employee
    public List<Task> getTasksByAssignedTo(int userId) {

        String sql = """
                SELECT DISTINCT t.*
                FROM tasks t
                LEFT JOIN task_assignments ta ON t.id = ta.task_id
                WHERE t.assigned_to = ?
                   OR ta.employee_id = ?
                ORDER BY t.id DESC
                """;

        return jdbcTemplate.query(sql, this::mapTask, userId, userId);
    }

    // Get tasks awaiting admin approval
    public List<Task> getPendingApprovalTasks() {

        String sql = """
                SELECT *
                FROM tasks
                WHERE approval_status = 'PENDING'
                ORDER BY id DESC
                """;

        return jdbcTemplate.query(sql, this::mapTask);
    }

    // Approve or reject a task
    public int updateApprovalStatus(
            int taskId, String approvalStatus, int adminId) {

        String sql = """
                UPDATE tasks
                SET approval_status = ?, approved_by = ?
                WHERE id = ?
                """;

        return jdbcTemplate.update(
                sql, approvalStatus, adminId, taskId
        );
    }

    // Assign a task to multiple employees
    public void assignTaskToEmployees(
            int taskId, List<Integer> employeeIds) {

        String deleteSql =
                "DELETE FROM task_assignments WHERE task_id = ?";

        jdbcTemplate.update(deleteSql, taskId);

        String insertSql = """
                INSERT INTO task_assignments (task_id, employee_id)
                VALUES (?, ?)
                """;

        for (Integer employeeId : employeeIds) {
            jdbcTemplate.update(insertSql, taskId, employeeId);
        }

        Integer firstEmployee = employeeIds.isEmpty()
                ? null : employeeIds.get(0);

        String updateSql =
                "UPDATE tasks SET assigned_to = ? WHERE id = ?";

        jdbcTemplate.update(updateSql, firstEmployee, taskId);
    }

    // Get task by ID
    public Task getTaskById(int id) {

        String sql = "SELECT * FROM tasks WHERE id = ?";

        List<Task> tasks = jdbcTemplate.query(
                sql, this::mapTask, id
        );

        return tasks.isEmpty() ? null : tasks.get(0);
    }

    // Update task details
    public int updateTask(Task task) {

        String sql = """
                UPDATE tasks
                SET title = ?, description = ?, priority = ?,
                    status = ?, due_date = ?, project_id = ?,
                    assigned_to = ?
                WHERE id = ?
                """;

        return jdbcTemplate.update(
                sql,
                task.getTitle(),
                task.getDescription(),
                task.getPriority(),
                task.getStatus(),
                task.getDueDate() == null
                        ? null : Date.valueOf(task.getDueDate()),
                task.getProjectId(),
                task.getAssignedTo(),
                task.getId()
        );
    }

    public int updateTask(int id, Task task) {
        task.setId(id);
        return updateTask(task);
    }

    // Delete task
    public int deleteTask(int id) {

        String sql = "DELETE FROM tasks WHERE id = ?";

        return jdbcTemplate.update(sql, id);
    }
}
