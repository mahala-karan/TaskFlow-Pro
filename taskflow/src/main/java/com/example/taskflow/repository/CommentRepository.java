
package com.example.taskflow.repository;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.example.taskflow.model.Comment;

@Repository
public class CommentRepository {

    private final JdbcTemplate jdbcTemplate;

    public CommentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int saveComment(Comment comment) {

        String sql = """
                INSERT INTO comments (task_id, user_id, comment)
                VALUES (?, ?, ?)
                """;

        return jdbcTemplate.update(
                sql,
                comment.getTaskId(),
                comment.getUserId(),
                comment.getComment()
        );
    }

    public List<Comment> getCommentsByTaskId(int taskId) {

        String sql = """
                SELECT * FROM comments
                WHERE task_id = ?
                ORDER BY created_at DESC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) ->
                new Comment(
                        rs.getInt("id"),
                        rs.getInt("task_id"),
                        rs.getInt("user_id"),
                        rs.getString("comment"),
                        rs.getTimestamp("created_at").toLocalDateTime()
                ),
                taskId
        );
    }
}
