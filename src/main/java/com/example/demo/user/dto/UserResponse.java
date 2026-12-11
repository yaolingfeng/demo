package com.example.demo.user.dto;

import java.time.Instant;

import com.example.demo.user.domain.UserRole;
import com.example.demo.user.domain.UserStatus;

/**
 * 用户信息响应体，不包含密码哈希。
 */
public record UserResponse(Long id, String username, String email, String displayName, String phone, UserRole role,
		UserStatus status, Instant createdAt, Instant updatedAt) {
}
