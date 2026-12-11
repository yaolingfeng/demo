package com.example.demo.user.dto;

import com.example.demo.user.domain.UserRole;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 更新用户资料的请求体。用户名不可修改，所有字段均为可选，传 null 表示不修改。
 */
public record UserUpdateRequest(

		@Email(message = "邮箱格式不正确")
		@Size(max = 128, message = "邮箱长度不能超过 128")
		String email,

		@Size(max = 64, message = "显示名称长度不能超过 64")
		String displayName,

		@Pattern(regexp = "^$|^[0-9+\\-() ]{6,20}$", message = "手机号格式不正确")
		String phone,

		UserRole role

) {
}
