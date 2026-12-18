package edu.sst.volunteershifthub.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Invalid input that bean validation cannot catch (e.g. blank search tag) -> HTTP 400. */
public class BadRequestException extends ResponseStatusException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
