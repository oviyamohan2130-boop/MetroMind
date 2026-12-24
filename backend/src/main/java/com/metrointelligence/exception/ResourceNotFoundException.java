package com.metrointelligence.exception;

/**
 * Thrown when a requested simulation run, train, station, or disruption does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
