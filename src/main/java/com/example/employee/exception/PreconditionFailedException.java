package com.example.employee.exception;

/** Thrown when an If-Match header does not match the current ETag; mapped to 412 Precondition Failed. */
public class PreconditionFailedException extends RuntimeException {

    public PreconditionFailedException(String expected, String actual) {
        super("If-Match " + expected + " does not match the current ETag " + actual);
    }
}
