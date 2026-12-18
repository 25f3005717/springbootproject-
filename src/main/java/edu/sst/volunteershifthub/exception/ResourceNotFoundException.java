package edu.sst.volunteershifthub.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Missing record or missing owner -> HTTP 404. */
public class ResourceNotFoundException extends ResponseStatusException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
