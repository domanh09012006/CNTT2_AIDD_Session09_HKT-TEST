package com.pawcare.exception;

import org.springframework.http.HttpStatus;

/**
 * Domain/business exception carrying the HTTP status code to return to clients.
 */
public class ApiException extends RuntimeException {
  private final HttpStatus status;

  public ApiException(HttpStatus status, String message) {
    super(message);
    this.status = status;
  }

  public HttpStatus getStatus() {
    return status;
  }
}
