
package com.example.taskflow.service;

import com.example.taskflow.model.User;
import com.example.taskflow.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public String register(User user) {

        if (userRepository.findByEmail(user.getEmail()) != null) {
            return "Email already registered";
        }

        user.setPassword(
                passwordEncoder.encode(user.getPassword())
        );

        user.setRole("EMPLOYEE");

        userRepository.saveUser(user);

        return "Registration successful";
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email);
    }
}
