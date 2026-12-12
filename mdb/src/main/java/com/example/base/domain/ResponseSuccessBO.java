package com.example.base.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * STAND-IN for the real ResponseSuccessBO. Do not copy. Fields are guessed;
 * in the real code, build it the way existing controllers do.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResponseSuccessBO<T> {

    private String code;
    private String message;
    private T result;

    public static <T> ResponseSuccessBO<T> success(T result) {
        return new ResponseSuccessBO<>("0", "success", result);
    }
}
