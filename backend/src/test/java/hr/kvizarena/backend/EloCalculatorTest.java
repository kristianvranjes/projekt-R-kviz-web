package hr.kvizarena.backend;

import hr.kvizarena.backend.service.EloCalculator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EloCalculatorTest {

    @Test
    void jednakiIgraci() {
        assertEquals(0.5, EloCalculator.expected(1000, 1000), 1e-9);
        assertEquals(16, EloCalculator.change(1000, 1000, 1));
        assertEquals(-16, EloCalculator.change(1000, 1000, 0));
        assertEquals(0, EloCalculator.change(1000, 1000, 0.5));
    }

    @Test
    void slabijiDobivaViseZaPobjedu() {
        int underdog = EloCalculator.change(1000, 1400, 1);
        int favourite = EloCalculator.change(1400, 1000, 1);
        assertTrue(underdog > favourite);
        assertEquals(29, underdog);
        assertEquals(3, favourite);
    }
}
