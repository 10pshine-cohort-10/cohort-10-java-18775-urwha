package com.tenpearls.contactmanagement.common.exception;

/** 429: the caller has to wait before trying again, e.g. after too many failed logins. */
public class TooManyRequestsException extends AppException {

    public TooManyRequestsException(String message) {
        super(ErrorCode.TOO_MANY_REQUESTS, message);
    }
}
