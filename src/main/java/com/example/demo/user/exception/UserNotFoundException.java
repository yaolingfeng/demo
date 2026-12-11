package com.example.demo.user.exception;

/**
 * 用户不存在。
 */
public class UserNotFoundException extends RuntimeException {

	public UserNotFoundException(Long id) {
		super("用户不存在: id=" + id);
	}

}
