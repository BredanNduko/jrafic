import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class RouteTest {
    @Test
    void hasThreeRoutes() {
        assertEquals(3, Route.values().length);
    }

    @Test
    void colorsAreDistinct() {
        Set<Integer> rgb = new HashSet<>();
        for (Route r : Route.values()) rgb.add(r.color.getRGB());
        assertEquals(3, rgb.size());
    }

    @Test
    void expectedColors() {
        assertEquals(0x1E90FF, Route.STRAIGHT.color.getRGB() & 0xFFFFFF);
        assertEquals(0xFF8C00, Route.LEFT.color.getRGB() & 0xFFFFFF);
        assertEquals(0xFFD700, Route.RIGHT.color.getRGB() & 0xFFFFFF);
    }
}
