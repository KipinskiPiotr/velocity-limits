package io.github.kipinskipiotr.velocity.request;

public class InvalidLoadRequestException extends RuntimeException {

    public InvalidLoadRequestException(String message) {
        super(message);
    }

    public InvalidLoadRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}
