package dev.meak.auth;

public class ExpiredStateParameterException extends InvalidStateParameterException {

    public ExpiredStateParameterException() {
    }

    ExpiredStateParameterException(StateParameterPayload payload) {
        super("State parameter has expired", payload);
    }
}
