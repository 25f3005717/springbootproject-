package edu.sst.volunteershifthub.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Contact email already used by another profile -> HTTP 409. */
public class DuplicateEmailException extends ResponseStatusException {

    public DuplicateEmailException(String email) {
        super(HttpStatus.CONFLICT, "Contact email already in use: " + email);
    }
}
