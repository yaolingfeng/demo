package com.example.demo.user.exception;

/**
 * 用户名或邮箱冲突。
 */
public class DuplicateUserException extends RuntimeException {

	private final String field;

	public DuplicateUserException(String field, String value) {
		super(field + " 已被占用: " + value);
		this.field = field;
	}

	public String getField() {
		return this.field;
	}

}
