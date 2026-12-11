package com.example.demo.user.web;

import java.net.URI;

import com.example.demo.user.domain.UserRole;
import com.example.demo.user.domain.UserStatus;
import com.example.demo.user.dto.PageResponse;
import com.example.demo.user.dto.PasswordUpdateRequest;
import com.example.demo.user.dto.UserCreateRequest;
import com.example.demo.user.dto.UserResponse;
import com.example.demo.user.dto.UserStatusUpdateRequest;
import com.example.demo.user.dto.UserUpdateRequest;
import com.example.demo.user.service.UserService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * 用户管理 REST 接口。
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	/**
	 * 创建用户。
	 */
	@PostMapping
	public ResponseEntity<UserResponse> create(@Valid @RequestBody UserCreateRequest request) {
		UserResponse created = this.userService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
			.path("/{id}")
			.buildAndExpand(created.id())
			.toUri();
		return ResponseEntity.created(location).body(created);
	}

	/**
	 * 分页查询用户，支持关键字、状态、角色过滤与排序。
	 */
	@GetMapping
	public PageResponse<UserResponse> list(@RequestParam(required = false) String keyword,
			@RequestParam(required = false) UserStatus status, @RequestParam(required = false) UserRole role,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
			@RequestParam(defaultValue = "createdAt") String sort,
			@RequestParam(defaultValue = "desc") String direction) {
		return this.userService.list(keyword, status, role, page, size, sort, direction);
	}

	/**
	 * 查询用户详情。
	 */
	@GetMapping("/{id}")
	public UserResponse get(@PathVariable Long id) {
		return this.userService.get(id);
	}

	/**
	 * 更新用户资料，用户名不可修改。
	 */
	@PutMapping("/{id}")
	public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
		return this.userService.update(id, request);
	}

	/**
	 * 修改用户状态（启用、停用、锁定）。
	 */
	@PatchMapping("/{id}/status")
	public UserResponse changeStatus(@PathVariable Long id, @Valid @RequestBody UserStatusUpdateRequest request) {
		return this.userService.changeStatus(id, request.status());
	}

	/**
	 * 重置用户密码。
	 */
	@PutMapping("/{id}/password")
	public ResponseEntity<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody PasswordUpdateRequest request) {
		this.userService.resetPassword(id, request.newPassword());
		return ResponseEntity.noContent().build();
	}

	/**
	 * 删除用户。
	 */
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		this.userService.delete(id);
		return ResponseEntity.noContent().build();
	}

}
