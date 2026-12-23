
package com.example.taskflow.repository;

import java.util.List;

import com.example.taskflow.model.Project;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ProjectRepository {

    private final JdbcTemplate jdbcTemplate;

    public ProjectRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int saveProject(Project project) {
        String sql = """
                INSERT INTO projects (name, description, created_by)
                VALUES (?, ?, ?)
                """;

        return jdbcTemplate.update(
                sql,
                project.getName(),
                project.getDescription(),
                project.getCreatedBy()
        );
    }

    public List<Project> getAllProjects() {
        String sql = "SELECT * FROM projects ORDER BY id DESC";

        return jdbcTemplate.query(sql, (rs, rowNum) ->
                new Project(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getInt("created_by")
                )
        );
    }

    public Project getProjectById(int id) {
        String sql = "SELECT * FROM projects WHERE id = ?";

        List<Project> projects = jdbcTemplate.query(sql, (rs, rowNum) ->
                new Project(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("description"),
                        rs.getInt("created_by")
                ), id);

        return projects.isEmpty() ? null : projects.get(0);
    }

    public int updateProject(Project project) {
        String sql = """
                UPDATE projects
                SET name = ?, description = ?
                WHERE id = ?
                """;

        return jdbcTemplate.update(
                sql,
                project.getName(),
                project.getDescription(),
                project.getId()
        );
    }

    public int deleteProject(int id) {
        return jdbcTemplate.update(
                "DELETE FROM projects WHERE id = ?", id
        );
    }
}
