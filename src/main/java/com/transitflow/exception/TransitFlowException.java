package com.transitflow.exception;

/**
 * Base abstract exception for all domain and operational exceptions in TransitFlow.
 * Demonstrates OOP Exception Hierarchy design.
 */
public abstract class TransitFlowException extends RuntimeException {

    protected TransitFlowException(String message) {
        super(message);
    }

    protected TransitFlowException(String message, Throwable cause) {
        super(message, cause);
    }
}
