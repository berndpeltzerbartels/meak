package dev.meak.auth.idp;

import lombok.Data;
import dev.meak.auth.StateParameterPayload;

@Data
public class ExternalIDPStateData {
    private final String code;
    private final String state;
    private final StateParameterPayload stateParameterPayload;
}
