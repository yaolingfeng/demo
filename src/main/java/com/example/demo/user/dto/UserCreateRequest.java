package com.example.demo.user.dto;

import com.example.demo.user.domain.UserRole;
import com.example.demo.user.domain.UserStatus;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 创建用户的请求体。密码为只写字段。
 */
public record UserCreateRequest(

		@NotBlank(message = "用户名不能为空")
		@Pattern(regexp = "^[A-Za-z0-9_.-]{3,32}$", message = "用户名只能包含字母、数字、下划线、点和中划线，长度 3-32")
		String username,

		@NotBlank(message = "邮箱不能为空")
		@Email(message = "邮箱格式不正确")
		@Size(max = 128, message = "邮箱长度不能超过 128")
		String email,

		@NotBlank(message = "显示名称不能为空")
		@Size(max = 64, message = "显示名称长度不能超过 64")
		String displayName,

		@Pattern(regexp = "^$|^[0-9+\\-() ]{6,20}$", message = "手机号格式不正确")
		String phone,

		@NotBlank(message = "密码不能为空")
		@Size(min = 8, max = 64, message = "密码长度需在 8-64 之间")
		@Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "密码必须同时包含字母和数字")
		String password,

		@NotNull(message = "角色不能为空")
		UserRole role,

		UserStatus status

) {
}
