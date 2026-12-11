package com.example.demo.user.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * 用户聚合。密码只保存加盐哈希，不会出现在任何响应中。
 */
public class User {

	private final Long id;

	private final String username;

	private String passwordHash;

	private String email;

	private String displayName;

	private String phone;

	private UserRole role;

	private UserStatus status;

	private final Instant createdAt;

	private Instant updatedAt;

	public User(Long id, String username, String passwordHash, String email, String displayName, String phone,
			UserRole role, UserStatus status, Instant createdAt, Instant updatedAt) {
		this.id = id;
		this.username = username;
		this.passwordHash = passwordHash;
		this.email = email;
		this.displayName = displayName;
		this.phone = phone;
		this.role = role;
		this.status = status;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public Long getId() {
		return this.id;
	}

	public String getUsername() {
		return this.username;
	}

	public String getPasswordHash() {
		return this.passwordHash;
	}

	public void setPasswordHash(String passwordHash) {
		this.passwordHash = passwordHash;
	}

	public String getEmail() {
		return this.email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getDisplayName() {
		return this.displayName;
	}

	public void setDisplayName(String displayName) {
		this.displayName = displayName;
	}

	public String getPhone() {
		return this.phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public UserRole getRole() {
		return this.role;
	}

	public void setRole(UserRole role) {
		this.role = role;
	}

	public UserStatus getStatus() {
		return this.status;
	}

	public void setStatus(UserStatus status) {
		this.status = status;
	}

	public Instant getCreatedAt() {
		return this.createdAt;
	}

	public Instant getUpdatedAt() {
		return this.updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

	/**
	 * 判断账号是否可登录。只有 ACTIVE 状态返回 true。
	 */
	public boolean isLoginAllowed() {
		return this.status == UserStatus.ACTIVE;
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof User user)) {
			return false;
		}
		return Objects.equals(this.id, user.id);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.id);
	}

}
