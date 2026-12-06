package com.labellens.fx.api;

/** An error from the LabelLens API, with the HTTP status (0 when the server could not be reached). */
public class ApiException extends Exception {

    private static final long serialVersionUID = 1L;

    private final int status;

    public ApiException(String message, int status) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }

    public boolean isUnauthorized() {
        return status == 401;
    }
}
