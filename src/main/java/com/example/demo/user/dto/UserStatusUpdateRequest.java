package com.example.demo.user.dto;

import com.example.demo.user.domain.UserStatus;

import jakarta.validation.constraints.NotNull;

/**
 * 修改用户状态的请求体。
 */
public record UserStatusUpdateRequest(

		@NotNull(message = "状态不能为空")
		UserStatus status

) {
}
