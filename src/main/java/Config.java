public final class Config {
    private Config() {}

    // geometry (y points down)
    static final double SIZE = 800, C = SIZE / 2;
    static final double HALF = 40;     // half of road width (40 px lanes)
    static final double OFF = 20;      // lane centre offset from the road centre line

    // vehicles
    static final double VEH_LEN = 34, VEH_W = 18, GAP = 12, SPEED = 110;   // px, px/s

    // congestion rule: capacity = floor(lane_length / (vehicle_length + safety_gap))
    static final double LANE_LEN = C - HALF;
    static final int CAPACITY = (int) Math.floor(LANE_LEN / (VEH_LEN + GAP));
    static final double STOP_S = LANE_LEN;                    // path distance of the stop line
    static final double STOP_TARGET = STOP_S - VEH_LEN / 2;   // car centre when its front touches the line
    static final double MIN_GREEN = 3;

    // approach: 0 = North, 1 = South, 2 = West, 3 = East. Value = heading of the car.
    static final double[][] DIRS = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
    static final String[] NAMES = {"North", "South", "West", "East"};
}