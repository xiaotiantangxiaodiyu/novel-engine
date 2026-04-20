package com.github.wangjun.novelcompressor.split.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/**
 * 将本接口的校验失败与 {@link ResponseStatusException} 统一为 {@link TextSummaryApiResponse} 外形。
 */
@RestControllerAdvice(basePackages = "com.github.wangjun.novelcompressor.split.api")
public class TextSummaryApiExceptionHandler {

	@ExceptionHandler(ResponseStatusException.class)
	public ResponseEntity<TextSummaryApiResponse> handleResponseStatus(ResponseStatusException ex) {
		HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
		HttpStatus resolved = status != null ? status : HttpStatus.INTERNAL_SERVER_ERROR;
		String msg = ex.getReason() != null ? ex.getReason() : resolved.getReasonPhrase();
		return ResponseEntity.status(resolved).body(TextSummaryApiResponse.fail(resolved.value(), msg));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<TextSummaryApiResponse> handleValidation(MethodArgumentNotValidException ex) {
		String msg = ex.getBindingResult().getFieldErrors().stream()
				.findFirst()
				.map(err -> err.getField() + ": " + err.getDefaultMessage())
				.orElse("参数校验失败");
		return ResponseEntity.badRequest().body(TextSummaryApiResponse.fail(HttpStatus.BAD_REQUEST.value(), msg));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<TextSummaryApiResponse> handleNotReadable(HttpMessageNotReadableException ex) {
		return ResponseEntity.badRequest()
				.body(TextSummaryApiResponse.fail(HttpStatus.BAD_REQUEST.value(), "请求体不是合法 JSON"));
	}
}
