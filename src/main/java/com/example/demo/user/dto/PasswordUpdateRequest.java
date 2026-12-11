package com.example.demo.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 重置密码的请求体。
 */
public record PasswordUpdateRequest(

		@NotBlank(message = "密码不能为空")
		@Size(min = 8, max = 64, message = "密码长度需在 8-64 之间")
		@Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "密码必须同时包含字母和数字")
		String newPassword

) {
}
