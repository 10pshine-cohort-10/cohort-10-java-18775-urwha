package com.tenpearls.contactmanagement.common.exception;

/** 401: the caller could not be authenticated, e.g. wrong login credentials. */
public class UnauthorizedException extends AppException {

    public UnauthorizedException(String message) {
        super(ErrorCode.UNAUTHORIZED, message);
    }
}
