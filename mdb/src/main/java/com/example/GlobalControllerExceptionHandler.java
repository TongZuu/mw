package com.example;

import com.example.mdb.error.ErrorNotFoundException;
import com.example.mdb.error.ResultException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * STAND-IN for the existing handler. Do not copy. The real one decides the status codes and body;
 * the tests here assume ErrorNotFoundException → 404 and ResultException → 400.
 */
@RestControllerAdvice
public class GlobalControllerExceptionHandler {

    @ExceptionHandler(ErrorNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ErrorNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("code", "404", "message", ex.getMessage()));
    }

    @ExceptionHandler(ResultException.class)
    public ResponseEntity<Map<String, Object>> handleResult(ResultException ex) {
        return ResponseEntity.badRequest().body(Map.of("code", ex.getCode(), "message", ex.getMessage()));
    }
}
