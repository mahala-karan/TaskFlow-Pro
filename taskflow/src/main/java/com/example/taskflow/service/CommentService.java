
package com.example.taskflow.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.taskflow.model.Comment;
import com.example.taskflow.repository.CommentRepository;

@Service
public class CommentService {

    private final CommentRepository commentRepository;

    public CommentService(CommentRepository commentRepository) {
        this.commentRepository = commentRepository;
    }

    public int addComment(Comment comment) {
        return commentRepository.saveComment(comment);
    }

    public List<Comment> getCommentsByTaskId(int taskId) {
        return commentRepository.getCommentsByTaskId(taskId);
    }
}
