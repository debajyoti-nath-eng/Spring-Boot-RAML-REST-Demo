package com.example.employee.exception;

/** Thrown when an e-mail address is already used by another employee; mapped to 409 Conflict. */
public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String email) {
        super("E-mail address " + email + " is already in use");
    }
}
