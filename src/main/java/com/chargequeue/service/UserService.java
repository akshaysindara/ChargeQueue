package com.chargequeue.service;

import com.chargequeue.dto.AuthDtos;
import com.chargequeue.entity.User;
import com.chargequeue.exception.ResourceNotFoundException;
import com.chargequeue.mapper.EntityMapper;
import com.chargequeue.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final EntityMapper mapper;

    public User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    public AuthDtos.UserProfileResponse getProfile(Long userId) {
        return mapper.toUserProfile(getUserById(userId));
    }

    @Transactional
    public AuthDtos.UserProfileResponse updateProfile(Long userId, AuthDtos.UpdateProfileRequest req) {
        User user = getUserById(userId);
        user.setFullName(req.getFullName().trim());
        user.setMobileNumber(req.getMobileNumber().trim());
        return mapper.toUserProfile(userRepository.save(user));
    }
}
