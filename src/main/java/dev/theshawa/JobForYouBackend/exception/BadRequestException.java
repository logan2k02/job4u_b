package dev.theshawa.JobForYouBackend.exception;

public class BadRequestException extends ApiException {
    public BadRequestException(String errorCode, String message) {
        super(errorCode, message);
    }
}
