import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {
    @Test
    void capacityFollowsCongestionRule() {
        assertEquals((int) Math.floor(Config.LANE_LEN / (Config.VEH_LEN + Config.GAP)), Config.CAPACITY);
        assertEquals(7, Config.CAPACITY);
    }

    @Test
    void stopTargetIsHalfACarBeforeTheLine() {
        assertEquals(Config.STOP_S - Config.VEH_LEN / 2, Config.STOP_TARGET, 1e-9);
    }

    @Test
    void fourApproachesWithUnitHeadings() {
        assertEquals(4, Config.DIRS.length);
        assertEquals(4, Config.NAMES.length);
        for (double[] d : Config.DIRS)
            assertEquals(1.0, Math.hypot(d[0], d[1]), 1e-9);
    }
}
