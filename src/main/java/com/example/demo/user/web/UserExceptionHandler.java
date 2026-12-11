package com.example.demo.user.web;

import java.net.URI;
import java.util.List;

import com.example.demo.user.exception.DuplicateUserException;
import com.example.demo.user.exception.UserNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 统一异常处理，按 RFC 9457 返回 ProblemDetail。
 */
@RestControllerAdvice
public class UserExceptionHandler {

	@ExceptionHandler(UserNotFoundException.class)
	public ResponseEntity<ProblemDetail> handleNotFound(UserNotFoundException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		problem.setTitle("用户不存在");
		problem.setType(URI.create("urn:problem:user-not-found"));
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
	}

	@ExceptionHandler(DuplicateUserException.class)
	public ResponseEntity<ProblemDetail> handleDuplicate(DuplicateUserException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		problem.setTitle("用户已存在");
		problem.setType(URI.create("urn:problem:user-duplicate"));
		problem.setProperty("field", ex.getField());
		return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex) {
		List<ValidationError> errors = ex.getBindingResult()
			.getFieldErrors()
			.stream()
			.map(this::toValidationError)
			.toList();
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "请求参数校验失败");
		problem.setTitle("参数校验失败");
		problem.setType(URI.create("urn:problem:validation-failed"));
		problem.setProperty("errors", errors);
		return ResponseEntity.badRequest().body(problem);
	}

	@ExceptionHandler({ IllegalArgumentException.class, MethodArgumentTypeMismatchException.class,
			HttpMessageNotReadableException.class })
	public ResponseEntity<ProblemDetail> handleBadRequest(Exception ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
		problem.setTitle("请求参数不合法");
		problem.setType(URI.create("urn:problem:bad-request"));
		return ResponseEntity.badRequest().body(problem);
	}

	private ValidationError toValidationError(FieldError fieldError) {
		return new ValidationError(fieldError.getField(), fieldError.getDefaultMessage());
	}

	/**
	 * 字段级校验错误。
	 */
	public record ValidationError(String field, String message) {
	}

}
