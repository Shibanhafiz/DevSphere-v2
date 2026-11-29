package com.devsphere.backend.util;

import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

public record PageRequest(int page, int size) {
    public PageRequest {
        if (page < 0) throw new ResponseStatusException(BAD_REQUEST, "Page must be zero or greater.");
        if (size < 1 || size > 100) throw new ResponseStatusException(BAD_REQUEST, "Page size must be between 1 and 100.");
        if ((long) page * size > Integer.MAX_VALUE) {
            throw new ResponseStatusException(BAD_REQUEST, "Requested page offset is too large.");
        }
    }

    public static PageRequest of(int page, int size) {
        return new PageRequest(page, size);
    }

    public int offset() {
        return Math.multiplyExact(page, size);
    }
}
