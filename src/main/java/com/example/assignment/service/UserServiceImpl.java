package com.example.assignment.service;

import com.example.assignment.dto.UserRequest;
import com.example.assignment.dto.UserResponse;
import com.example.assignment.exception.UserNotFoundException;
import com.example.assignment.mapper.UserMapper;
import com.example.assignment.model.User;
import com.example.assignment.repository.InMemoryUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final InMemoryUserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Override
    public UserResponse getUserById(Long userId) {
        User found = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        return userMapper.toResponse(found);
    }

    @Override
    public UserResponse createUser(UserRequest request) {
        User created = userRepository.save(userMapper.toEntity(request));
        log.info("event=user_created userId={}", created.getId());
        return userMapper.toResponse(created);
    }

    @Override
    public UserResponse updateUser(Long userId, UserRequest request) {
        User replacement = userMapper.toEntity(userId, request);
        User updated = userRepository.update(userId, replacement)
                .orElseThrow(() -> new UserNotFoundException(userId));
        log.info("event=user_updated userId={}", updated.getId());
        return userMapper.toResponse(updated);
    }

    @Override
    public void deleteUser(Long userId) {
        if (!userRepository.deleteById(userId)) {
            throw new UserNotFoundException(userId);
        }
        log.info("event=user_deleted userId={}", userId);
    }
}
