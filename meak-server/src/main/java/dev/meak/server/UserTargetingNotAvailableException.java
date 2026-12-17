package dev.meak.server;

public class UserTargetingNotAvailableException extends IllegalStateException {

    public UserTargetingNotAvailableException() {
        super("User-targeted refresh events require the MEAK authentication module. " +
                "Add 'dev.meak:meak-authentication' to your application or publish to client targets instead.");
    }
}
