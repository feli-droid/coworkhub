package com.coworkhub.business.exception;

public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException of(String resource, Long id) {
        return new NotFoundException("No existe " + resource + " con id " + id);
    }
}