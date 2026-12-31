package dev.meak.boot.test;

import dev.meak.context.Inject;
import dev.meak.test.Captor;
import dev.meak.test.Spy;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@MeakTest(SpyIntegrationTest.Checkout.class)
class SpyIntegrationTest {
    @Spy
    private PriceCalculator calculator;

    @Captor
    private ArgumentCaptor<Integer> seats;

    @Inject
    private Checkout checkout;

    @Test
    void injectedSpyRunsTheRealMethodAndCapturesItsArgument() {
        assertEquals(80, checkout.total());
        verify(calculator).quote(seats.capture());
        assertEquals(4, seats.getValue());
    }

    static class PriceCalculator {
        int quote(int seats) {
            return seats * 20;
        }
    }

    record Checkout(PriceCalculator calculator) {
        int total() {
            return calculator.quote(4);
        }
    }
}
