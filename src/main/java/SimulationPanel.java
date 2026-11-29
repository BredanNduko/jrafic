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

public class SimulationPanel extends JPanel {
    private final List<Vehicle> vehicles = new ArrayList<>();
    private final TrafficController controller = new TrafficController();
    private final Random random = new Random();
    private long lastNanos = 0L;

    public SimulationPanel() {
        setPreferredSize(new Dimension((int) Config.SIZE, (int) Config.SIZE));
        setFocusable(true);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP:
                        spawnFrom(1); // South -> North
                        break;
                    case KeyEvent.VK_DOWN:
                        spawnFrom(0); // North -> South
                        break;
                    case KeyEvent.VK_RIGHT:
                        spawnFrom(2); // West -> East
                        break;
                    case KeyEvent.VK_LEFT:
                        spawnFrom(3); // East -> West
                        break;
                    case KeyEvent.VK_R:
                        spawnFrom(random.nextInt(4));
                        break;
                    case KeyEvent.VK_ESCAPE:
                        System.exit(0);
                        break;
                    default:
                        break;
                }
            }
        });

        new Timer(16, e -> {
            long now = System.nanoTime();
            if (lastNanos != 0L) {
                double dt = Math.min((now - lastNanos) / 1e9, 0.05);
                step(dt);
            }
            lastNanos = now;
            repaint();
        }).start();
    }

    public void spawnFrom(int approach) {
        int capacity = TrafficController.laneCapacity();
        if (controller.queuedCount(approach, vehicles) >= capacity) {
            return;
        }
        double minSpawnClearance = Config.VEH_LEN + Config.GAP + 6.0;
        for (Vehicle v : vehicles) {
            if (v.approach == approach && v.s < minSpawnClearance) {
                return;
            }
        }
        Route[] routes = Route.values();
        Route chosenRoute = routes[random.nextInt(routes.length)];
        vehicles.add(new Vehicle(approach, chosenRoute));
    }

    private void step(double dt) {
        controller.update(dt, vehicles);
        int green = controller.getGreenApproach();

        for (int a = 0; a < 4; a++) {
            List<Vehicle> laneVehicles = new ArrayList<>();
            for (Vehicle v : vehicles) {
                if (v.approach == a) {
                    laneVehicles.add(v);
                }
            }
            laneVehicles.sort((u, v) -> Double.compare(v.s, u.s));

            boolean isGreen = (a == green);
            for (int i = 0; i < laneVehicles.size(); i++) {
                Vehicle v = laneVehicles.get(i);
                double allowedMaxS = v.pathTotal;
                v.braking = false;

                double frontS = v.s + Config.VEH_LEN / 2.0;
                if (!isGreen && frontS <= Config.STOP_S + 1e-6) {
                    allowedMaxS = Math.min(allowedMaxS, Config.STOP_TARGET);
                }

                if (i > 0) {
                    Vehicle ahead = laneVehicles.get(i - 1);
                    double followLimit = ahead.s - Config.VEH_LEN - Config.GAP;
                    if (followLimit < allowedMaxS) {
                        allowedMaxS = followLimit;
                    }
                }

                if (v.s < allowedMaxS - 1e-6) {
                    v.s = Math.min(allowedMaxS, v.s + Config.SPEED * dt);
                } else if (v.s < v.pathTotal - 1e-6 && allowedMaxS < v.pathTotal - 1e-6) {
                    v.braking = true;
                }
            }
        }

        vehicles.removeIf(v -> v.s >= v.pathTotal - 0.5);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Background
        g2.setColor(new Color(0x2E5B37));
        g2.fillRect(0, 0, (int) Config.SIZE, (int) Config.SIZE);

        // Roads
        g2.setColor(new Color(0x33373D));
        g2.fillRect((int) (Config.C - Config.HALF), 0, (int) (Config.HALF * 2), (int) Config.SIZE);
        g2.fillRect(0, (int) (Config.C - Config.HALF), (int) Config.SIZE, (int) (Config.HALF * 2));

        // Center divider lines
        g2.setColor(new Color(0xE8C547));
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL,
                0, new float[]{10f, 10f}, 0));
        g2.draw(new Line2D.Double(Config.C, 0, Config.C, Config.C - Config.HALF));
        g2.draw(new Line2D.Double(Config.C, Config.C + Config.HALF, Config.C, Config.SIZE));
        g2.draw(new Line2D.Double(0, Config.C, Config.C - Config.HALF, Config.C));
        g2.draw(new Line2D.Double(Config.C + Config.HALF, Config.C, Config.SIZE, Config.C));

        // Stop lines & traffic lights
        int green = controller.getGreenApproach();
        int capacity = TrafficController.laneCapacity();
        for (int a = 0; a < 4; a++) {
            double dx = Config.DIRS[a][0];
            double dy = Config.DIRS[a][1];
            double rx = -dy;
            double ry = dx;

            double laneCenterX = Config.C - Config.HALF * dx + Config.OFF * rx;
            double laneCenterY = Config.C - Config.HALF * dy + Config.OFF * ry;
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(3f));
            g2.draw(new Line2D.Double(
                laneCenterX - Config.OFF * rx, laneCenterY - Config.OFF * ry,
                laneCenterX + Config.OFF * rx, laneCenterY + Config.OFF * ry
            ));

            double sigX = Config.C - (Config.HALF + 16) * dx + (Config.HALF + 10) * rx;
            double sigY = Config.C - (Config.HALF + 16) * dy + (Config.HALF + 10) * ry;
            g2.setColor(Color.BLACK);
            g2.fillOval((int) sigX - 7, (int) sigY - 7, 14, 14);
            g2.setColor(green == a ? new Color(0x00E676) : new Color(0xFF1744));
            g2.fillOval((int) sigX - 5, (int) sigY - 5, 10, 10);

            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.drawString(
                Config.NAMES[a] + ": " + controller.queuedCount(a, vehicles) + "/" + capacity,
                (int) sigX - 18, (int) sigY - 12
            );
        }

        // Vehicles
        for (Vehicle v : vehicles) {
            double[] pose = v.poseAt(v.s);
            AffineTransform oldTransform = g2.getTransform();
            g2.translate(pose[0], pose[1]);
            g2.rotate(pose[2]);

            Shape body = new RoundRectangle2D.Double(
                -Config.VEH_LEN / 2.0, -Config.VEH_W / 2.0,
                Config.VEH_LEN, Config.VEH_W, 5, 5
            );
            g2.setColor(v.route.color);
            g2.fill(body);
            g2.setColor(v.braking ? Color.WHITE : Color.BLACK);
            g2.setStroke(new BasicStroke(v.braking ? 2f : 1.2f));
            g2.draw(body);

            g2.setColor(new Color(0x181A1F));
            g2.fillRect(
                (int) (Config.VEH_LEN / 2.0 - 9),
                (int) (-Config.VEH_W / 2.0 + 3),
                5,
                (int) (Config.VEH_W - 6)
            );

            g2.setTransform(oldTransform);
        }

        // HUD
        g2.setColor(new Color(0, 0, 0, 175));
        g2.fillRoundRect(12, 12, 275, 92, 10, 10);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2.drawString("Blue = Straight | Orange = Left | Yellow = Right", 22, 32);
        g2.drawString("Arrows: Spawn N/S/E/W | R: Random | Esc: Quit", 22, 52);
        g2.drawString("Signal: " + (green >= 0 ? Config.NAMES[green] + " GREEN" : "ALL RED"), 22, 72);
        g2.drawString("Lane Capacity: " + capacity + " vehicles", 22, 92);

        g2.dispose();
    }
}
