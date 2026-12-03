package io.github.kipinskipiotr.velocity.file;

class InvalidLoadRequestException extends RuntimeException {

    InvalidLoadRequestException(String message) {
        super(message);
    }

    InvalidLoadRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}
