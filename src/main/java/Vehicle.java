public class Vehicle {
    public final int approach;
    public final Route route;
    public final double pathTotal;
    public final double exitS;
    private final double[][] points;
    private final double[] cumDist;

    public double s = 0.0;
    public boolean braking = false;

    public Vehicle(int approach, Route route) {
        this.approach = approach;
        this.route = route;

        double dx = Config.DIRS[approach][0];
        double dy = Config.DIRS[approach][1];
        double rx = -dy;
        double ry = dx;

        double ex;
        double ey;
        switch (route) {
            case RIGHT:
                ex = rx;
                ey = ry;
                break;
            case LEFT:
                ex = -rx;
                ey = -ry;
                break;
            default:
                ex = dx;
                ey = dy;
                break;
        }

        double erx = -ey;
        double ery = ex;

        java.util.List<double[]> pts = new java.util.ArrayList<>();
        double[] start = {Config.C - Config.C * dx + Config.OFF * rx, Config.C - Config.C * dy + Config.OFF * ry};
        double[] entry = {Config.C - Config.HALF * dx + Config.OFF * rx, Config.C - Config.HALF * dy + Config.OFF * ry};
        double[] exit  = {Config.C + Config.HALF * ex + Config.OFF * erx, Config.C + Config.HALF * ey + Config.OFF * ery};
        double[] end   = {Config.C + Config.C * ex + Config.OFF * erx, Config.C + Config.C * ey + Config.OFF * ery};

        pts.add(start);
        pts.add(entry);

        if (route != Route.STRAIGHT) {
            double turnOffset = (route == Route.RIGHT) ? -Config.OFF : Config.OFF;
            double[] ctrl = {Config.C + turnOffset * dx + Config.OFF * rx, Config.C + turnOffset * dy + Config.OFF * ry};
            int steps = 16;
            for (int i = 1; i < steps; i++) {
                double u = (double) i / steps;
                double v = 1.0 - u;
                pts.add(new double[]{
                    v * v * entry[0] + 2.0 * v * u * ctrl[0] + u * u * exit[0],
                    v * v * entry[1] + 2.0 * v * u * ctrl[1] + u * u * exit[1]
                });
            }
        }

        pts.add(exit);
        int exitIdx = pts.size() - 1;
        pts.add(end);

        int n = pts.size();
        this.points = new double[n][2];
        this.cumDist = new double[n];
        for (int i = 0; i < n; i++) {
            this.points[i][0] = pts.get(i)[0];
            this.points[i][1] = pts.get(i)[1];
            if (i > 0) {
                this.cumDist[i] = this.cumDist[i - 1] + Math.hypot(
                    this.points[i][0] - this.points[i - 1][0],
                    this.points[i][1] - this.points[i - 1][1]
                );
            }
        }

        this.exitS = this.cumDist[exitIdx];
        this.pathTotal = this.cumDist[n - 1];
    }

    public double[] poseAt(double dist) {
        double clamped = Math.max(0.0, Math.min(dist, pathTotal));
        int i = 1;
        while (i < cumDist.length - 1 && cumDist[i] < clamped) {
            i++;
        }
        double seg = cumDist[i] - cumDist[i - 1];
        double u = (seg == 0.0) ? 0.0 : (clamped - cumDist[i - 1]) / seg;
        double x = points[i - 1][0] + u * (points[i][0] - points[i - 1][0]);
        double y = points[i - 1][1] + u * (points[i][1] - points[i - 1][1]);
        double angle = Math.atan2(points[i][1] - points[i - 1][1], points[i][0] - points[i - 1][0]);
        return new double[]{x, y, angle};
    }

    public void advance(double dt) {
        s = Math.min(pathTotal, s + Config.SPEED * dt);
    }
}
