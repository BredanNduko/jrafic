import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Road intersection simulation (Swing).
 * Run: javac RoadIntersection.java && java RoadIntersection
 *
 * Keys: UP spawns from south, DOWN from north, RIGHT from west, LEFT from east,
 *       R random side, ESC quits.
 * Route colours: STRAIGHT = blue, LEFT = orange, RIGHT = yellow.
 *
 * Strategy: adaptive, one approach gets green at a time (collision-free by construction).
 * Between phases everything is red until the junction box is empty. The next green goes
 * to the lane with the best score (queue + waiting time); a lane near its capacity
 * gets absolute priority and keeps its green extended while it stays near capacity.
 */
public class RoadIntersection extends JPanel {

    // ---- geometry (screen coords, y points down) ----
    static final double SIZE = 800, C = SIZE / 2;
    static final double HALF = 40;          // half of road width (40 px lanes)
    static final double OFF = 20;           // lane centre offset from road centre line
    // ---- vehicles ----
    static final double VEH_LEN = 34, VEH_W = 18, GAP = 12, SPEED = 110; // px, px/s
    // ---- congestion rule ----
    static final double LANE_LEN = C - HALF; // spawn point -> stop line
    static final int CAPACITY = (int) Math.floor(LANE_LEN / (VEH_LEN + GAP));
    static final double STOP_S = LANE_LEN;   // path distance of the stop line
    static final double STOP_TARGET = STOP_S - VEH_LEN / 2; // car centre when its front touches the line
    static final double MIN_GREEN = 3;

    // Approach index: 0 = North, 1 = South, 2 = West, 3 = East. Value = heading of the vehicle.
    static final double[][] DIRS = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
    static final String[] NAMES = {"North", "South", "West", "East"};

    enum Route {
        STRAIGHT(new Color(0x1E90FF)), LEFT(new Color(0xFF8C00)), RIGHT(new Color(0xFFD700));
        final Color color;
        Route(Color c) { color = c; }
    }

    /** Fixed polyline a vehicle follows: spawn -> stop line -> junction -> screen edge. */
    static class Path {
        final double[] x, y, cum;
        final double exitS, total;

        Path(int approach, Route route) {
            double dx = DIRS[approach][0], dy = DIRS[approach][1];
            double rx = -dy, ry = dx;                        // driver's right-hand side
            double ex, ey;                                   // exit heading
            switch (route) {
                case RIGHT: ex = rx;  ey = ry;  break;
                case LEFT:  ex = -rx; ey = -ry; break;
                default:    ex = dx;  ey = dy;  break;
            }
            double erx = -ey, ery = ex;
            List<double[]> p = new ArrayList<>();
            double[] start = {C - C * dx + OFF * rx, C - C * dy + OFF * ry};
            double[] entry = {C - HALF * dx + OFF * rx, C - HALF * dy + OFF * ry};
            double[] exit  = {C + HALF * ex + OFF * erx, C + HALF * ey + OFF * ery};
            double[] end   = {C + C * ex + OFF * erx, C + C * ey + OFF * ery};
            p.add(start);
            p.add(entry);
            if (route != Route.STRAIGHT) {                   // curve through the junction
                double t = route == Route.RIGHT ? -OFF : OFF;
                double[] ctrl = {C + t * dx + OFF * rx, C + t * dy + OFF * ry};
                int n = 16;
                for (int i = 1; i < n; i++) {
                    double u = (double) i / n, v = 1 - u;
                    p.add(new double[]{
                        v * v * entry[0] + 2 * v * u * ctrl[0] + u * u * exit[0],
                        v * v * entry[1] + 2 * v * u * ctrl[1] + u * u * exit[1]});
                }
            }
            p.add(exit);
            int exitIdx = p.size() - 1;
            p.add(end);
            int m = p.size();
            x = new double[m]; y = new double[m]; cum = new double[m];
            for (int i = 0; i < m; i++) {
                x[i] = p.get(i)[0];
                y[i] = p.get(i)[1];
                if (i > 0) cum[i] = cum[i - 1] + Math.hypot(x[i] - x[i - 1], y[i] - y[i - 1]);
            }
            exitS = cum[exitIdx];
            total = cum[m - 1];
        }

        /** returns {x, y, angleRadians} at distance s along the path */
        double[] at(double s) {
            s = Math.max(0, Math.min(s, total));
            int i = 1;
            while (i < cum.length - 1 && cum[i] < s) i++;
            double seg = cum[i] - cum[i - 1];
            double u = seg == 0 ? 0 : (s - cum[i - 1]) / seg;
            return new double[]{
                x[i - 1] + u * (x[i] - x[i - 1]),
                y[i - 1] + u * (y[i] - y[i - 1]),
                Math.atan2(y[i] - y[i - 1], x[i] - x[i - 1])};
        }
    }

    static class Vehicle {
        final int approach;
        final Route route;
        final Path path;
        double s = 0;
        boolean braking;                                             // true while the car is held back
        Vehicle(int a, Route r, Path p) { approach = a; route = r; path = p; }
    }

    // ---- state ----
    final Path[][] paths = new Path[4][3];
    final List<Vehicle> vehicles = new ArrayList<>();
    final double[] wait = new double[4];
    final Random rnd = new Random();
    int green = -1;        // -1 = all red
    double timer, duration;
    long lastNanos = 0;

    RoadIntersection() {
        setPreferredSize(new Dimension((int) SIZE, (int) SIZE));
        setFocusable(true);

        for (int a = 0; a < 4; a++)
            for (Route r : Route.values()) paths[a][r.ordinal()] = new Path(a, r);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP:     spawn(1); break;               // from south
                    case KeyEvent.VK_DOWN:   spawn(0); break;               // from north
                    case KeyEvent.VK_RIGHT:  spawn(2); break;               // from west
                    case KeyEvent.VK_LEFT:   spawn(3); break;               // from east
                    case KeyEvent.VK_R:      spawn(rnd.nextInt(4)); break;  // random side
                    case KeyEvent.VK_ESCAPE: System.exit(0); break;
                    default: break;
                }
            }
        });

        new javax.swing.Timer(16, e -> {
            long now = System.nanoTime();
            if (lastNanos != 0) update(Math.min((now - lastNanos) / 1e9, 0.05));
            lastNanos = now;
            repaint();
        }).start();
    }

    // ---- logic ----
    int count(int a) {
        int n = 0;
        for (Vehicle v : vehicles) if (v.approach == a && v.s <= STOP_TARGET + 1e-6) n++;
        return n;
    }

    boolean junctionOccupied() {
        for (Vehicle v : vehicles)
            if (v.s + VEH_LEN / 2 > STOP_S + 1e-6 && v.s - VEH_LEN / 2 < v.path.exitS + 4) return true;
        return false;
    }

    void spawn(int a) {
        if (count(a) >= CAPACITY) return;                            // lane full
        for (Vehicle v : vehicles)                                   // spawn area must be clear
            if (v.approach == a && v.s < VEH_LEN + GAP + 4) return;
        Route r = Route.values()[rnd.nextInt(3)];                    // random route, fixed for life
        vehicles.add(new Vehicle(a, r, paths[a][r.ordinal()]));
    }

    void control(double dt) {
        int[] cnt = new int[4];
        for (int a = 0; a < 4; a++) {
            cnt[a] = count(a);
            wait[a] = (cnt[a] > 0 && a != green) ? wait[a] + dt : 0;
        }
        if (green == -1) {
            if (junctionOccupied()) return;                          // all-red clearance
            int best = -1;
            double bestScore = 0;
            for (int a = 0; a < 4; a++) {
                if (cnt[a] == 0) continue;
                double score = cnt[a] + 0.6 * wait[a] + (cnt[a] >= CAPACITY - 1 ? 100 : 0);
                if (score > bestScore) { bestScore = score; best = a; }
            }
            if (best >= 0) {
                green = best;
                timer = 0;
                duration = Math.max(5, Math.min(20, 4 + 1.5 * cnt[best]));
            }
        } else {
            timer += dt;
            boolean urgent = cnt[green] >= CAPACITY - 1;             // lane near capacity: extend green
            if (timer >= MIN_GREEN && (cnt[green] == 0 || (timer >= duration && !urgent))) green = -1;
        }
    }

    void update(double dt) {
        control(dt);
        for (int a = 0; a < 4; a++) {
            List<Vehicle> lane = new ArrayList<>();
            for (Vehicle v : vehicles) if (v.approach == a) lane.add(v);
            lane.sort((p, q) -> Double.compare(q.s, p.s));           // front car first
            Vehicle leader = null;
            for (Vehicle v : lane) {
                double ns = v.s + SPEED * dt;                        // fixed velocity
                if (green != a && v.s <= STOP_TARGET + 1e-6)         // red light: stop at the line
                    ns = Math.min(ns, STOP_TARGET);
                if (leader != null)                                  // keep a safe distance
                    ns = Math.min(ns, leader.s - (VEH_LEN + GAP));
                double before = v.s;
                v.s = Math.max(v.s, ns);
                v.braking = (v.s - before) < SPEED * dt * 0.5;       // barely moving = braking
                leader = v;
            }
        }
        vehicles.removeIf(v -> v.s > v.path.total + VEH_LEN);
    }

    // ---- rendering ----
    double[] pt(int a, double along, double lateral) {
        double dx = DIRS[a][0], dy = DIRS[a][1];
        return new double[]{C + along * dx - lateral * dy, C + along * dy + lateral * dx};
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // grass and roads
        g.setColor(new Color(0x3b7d3b));
        g.fillRect(0, 0, (int) SIZE, (int) SIZE);
        g.setColor(new Color(0x444444));
        g.fillRect(0, (int) (C - HALF), (int) SIZE, (int) (2 * HALF));
        g.fillRect((int) (C - HALF), 0, (int) (2 * HALF), (int) SIZE);

        // dashed centre lines, stopping at the junction box
        g.setColor(new Color(0xFFD700));
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10, new float[]{14, 10}, 0));
        g.draw(new Line2D.Double(0, C, C - HALF, C));
        g.draw(new Line2D.Double(C + HALF, C, SIZE, C));
        g.draw(new Line2D.Double(C, 0, C, C - HALF));
        g.draw(new Line2D.Double(C, C + HALF, C, SIZE));

        // traffic lights at each stop line
        for (int a = 0; a < 4; a++) {
            double[] p1 = pt(a, -HALF, 0), p2 = pt(a, -HALF, 2 * OFF);
            Color c = (green == a) ? new Color(0x32CD32) : Color.RED;
            g.setColor(c);
            g.setStroke(new BasicStroke(5));
            g.draw(new Line2D.Double(p1[0], p1[1], p2[0], p2[1]));
            double[] lp = pt(a, -HALF - 8, 2 * OFF + 14);
            g.setColor(Color.BLACK);
            g.fillOval((int) lp[0] - 8, (int) lp[1] - 8, 16, 16);
            g.setColor(c);
            g.fillOval((int) lp[0] - 6, (int) lp[1] - 6, 12, 12);
        }
        g.setStroke(new BasicStroke(1));

        // cars
        for (Vehicle v : vehicles) {
            double[] p = v.path.at(v.s);
            AffineTransform old = g.getTransform();
            g.translate(p[0], p[1]);
            g.rotate(p[2]);
            g.setColor(v.route.color);
            g.fill(new RoundRectangle2D.Double(-VEH_LEN / 2, -VEH_W / 2, VEH_LEN, VEH_W, 6, 6));
            g.setColor(new Color(0x222222));                         // windshield
            g.fillRect((int) (VEH_LEN / 6), (int) (-VEH_W / 2 + 2), (int) (VEH_LEN / 5), (int) (VEH_W - 4));

            if (v.braking) {                                         // rear brake lights
                g.setColor(Color.RED);
                g.fillRect((int) (-VEH_LEN / 2), (int) (-VEH_W / 2 + 1), 3, 4);
                g.fillRect((int) (-VEH_LEN / 2), (int) (VEH_W / 2 - 5), 3, 4);
            }
            if (v.route != Route.STRAIGHT && v.s < v.path.exitS      // blinking turn signal
                    && (System.currentTimeMillis() / 300) % 2 == 0) {
                g.setColor(new Color(0xFFA500));
                int sy = v.route == Route.RIGHT ? (int) (VEH_W / 2 - 4) : (int) (-VEH_W / 2);
                g.fillRect((int) (VEH_LEN / 2 - 5), sy, 4, 4);
            }
            g.setTransform(old);
        }

        // queue counts and legend
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        for (int a = 0; a < 4; a++) {
            double[] p = pt(a, -C + 70, -34);
            g.drawString(NAMES[a] + " " + count(a) + "/" + CAPACITY, (int) p[0] - 30, (int) p[1]);
        }
        g.drawString("Blue: straight   Orange: left   Yellow: right    |  arrows / R: spawn, ESC: quit",
                10, (int) SIZE - 10);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Road Intersection");
            RoadIntersection panel = new RoadIntersection();
            frame.add(panel);
            frame.pack();
            frame.setResizable(false);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            panel.requestFocusInWindow();
        });
    }
}