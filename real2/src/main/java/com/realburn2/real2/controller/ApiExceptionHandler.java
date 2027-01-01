package com.realburn2.real2.controller;

import com.realburn2.real2.service.AnalysisFailedException;
import com.realburn2.real2.service.DuplicateUsernameException;
import com.realburn2.real2.service.LogNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.Map;

/** 자세한 원인은 서버 기록에만 남기고, 사용자에게는 무엇을 하면 되는지만 알려 준다. */
@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> invalidInput(MethodArgumentNotValidException e) {
        return Map.of("message", e.getBindingResult().getAllErrors().get(0).getDefaultMessage());
    }

    @ExceptionHandler(DuplicateUsernameException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> duplicateUsername() {
        return Map.of("message", "이미 사용 중인 아이디입니다.");
    }

    @ExceptionHandler(LogNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> logNotFound() {
        return Map.of("message", "기록을 찾을 수 없습니다.");
    }

    @ExceptionHandler(AnalysisFailedException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public Map<String, String> analysisFailed(AnalysisFailedException e) {
        log.warn("번아웃 분석 실패", e);
        return Map.of("message", "지금은 분석할 수 없습니다. 잠시 후 다시 시도해 주세요.");
    }
}
