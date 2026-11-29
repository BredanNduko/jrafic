import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PathTest {
    private static boolean onEdge(double x, double y) {
        double s = Config.SIZE;
        return Math.abs(x) < 1e-6 || Math.abs(y) < 1e-6
            || Math.abs(x - s) < 1e-6 || Math.abs(y - s) < 1e-6;
    }

    @Test
    void everyPathStartsAndEndsOnTheScreenEdge() {
        for (int a = 0; a < 4; a++)
            for (Route r : Route.values()) {
                RoadIntersection.Path p = new RoadIntersection.Path(a, r);
                double[] s = p.at(0), e = p.at(p.total);
                assertTrue(onEdge(s[0], s[1]), "start " + a + " " + r);
                assertTrue(onEdge(e[0], e[1]), "end " + a + " " + r);
            }
    }

    @Test
    void exitIsAfterStopLine() {
        for (int a = 0; a < 4; a++)
            for (Route r : Route.values()) {
                RoadIntersection.Path p = new RoadIntersection.Path(a, r);
                assertTrue(p.exitS > Config.STOP_S, "exit past stop line " + a + " " + r);
                assertTrue(p.total > p.exitS, "total past exit " + a + " " + r);
            }
    }

    @Test
    void straightFromNorthRunsDownTheLeftLane() {
        RoadIntersection.Path p = new RoadIntersection.Path(0, Route.STRAIGHT);
        double[] s = p.at(0);
        assertEquals(Config.C - Config.OFF, s[0], 1e-6);
        assertEquals(0, s[1], 1e-6);
        assertEquals(Math.PI / 2, s[2], 1e-6);
        assertEquals(Config.SIZE, p.total, 1e-6);
    }

    @Test
    void rightTurnIsTighterThanLeftTurn() {
        for (int a = 0; a < 4; a++) {
            double left = new RoadIntersection.Path(a, Route.LEFT).exitS;
            double right = new RoadIntersection.Path(a, Route.RIGHT).exitS;
            assertTrue(right < left, "approach " + a);
        }
    }
}
