package com.example.mdb.error;

import lombok.Getter;

/** STAND-IN for the existing ResultException (code, message). Do not copy. */
@Getter
public class ResultException extends Exception {

    private final String code;

    public ResultException(String code, String message) {
        super(message);
        this.code = code;
    }
}
