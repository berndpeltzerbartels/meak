package dev.meak.context.initmethod;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import dev.meak.context.Component;

@Component
@Getter
@RequiredArgsConstructor
class Comp2 {
    int getInt() {
        return 3;
    }
}
