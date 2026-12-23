
package com.example.taskflow.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import com.example.taskflow.model.Comment;
import com.example.taskflow.model.User;
import com.example.taskflow.repository.UserRepository;
import com.example.taskflow.service.CommentService;

@RestController
@RequestMapping("/api/tasks/{taskId}/comments")
public class CommentController {

    private final CommentService commentService;
    private final UserRepository userRepository;

    public CommentController(
            CommentService commentService,
            UserRepository userRepository) {
        this.commentService = commentService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<?> addComment(
            @PathVariable int taskId,
            @RequestBody Comment comment) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)) {
            return ResponseEntity.status(401).body("Unauthorized");
        }

        String email = jwtAuth.getToken().getSubject();

        User user = userRepository.findByEmail(email);

        if (user == null) {
            return ResponseEntity.status(401).body("User not found");
        }

        comment.setId(null);
        comment.setTaskId(taskId);
        comment.setUserId(user.getId());

        commentService.addComment(comment);

        return ResponseEntity.ok("Comment added successfully");
    }

    @GetMapping
    public ResponseEntity<List<Comment>> getComments(
            @PathVariable int taskId) {

        return ResponseEntity.ok(
                commentService.getCommentsByTaskId(taskId)
        );
    }
}
