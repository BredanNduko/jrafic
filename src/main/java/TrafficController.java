import java.util.List;

public class TrafficController {
    private int greenApproach = -1; // -1 means all-red clearance
    private double phaseTimer = 0.0;
    private double phaseDuration = 0.0;
    private final double[] waitTime = new double[4];

    public int getGreenApproach() {
        return greenApproach;
    }

    public static int laneCapacity() {
        return Math.max(1, (int) Math.floor(Config.LANE_LEN / (Config.VEH_LEN + Config.GAP)));
    }

    public int queuedCount(int approach, List<Vehicle> vehicles) {
        int count = 0;
        for (Vehicle v : vehicles) {
            if (v.approach == approach && v.s <= Config.STOP_TARGET + 1e-6) {
                count++;
            }
        }
        return count;
    }

    public boolean isJunctionOccupied(List<Vehicle> vehicles) {
        for (Vehicle v : vehicles) {
            double front = v.s + Config.VEH_LEN / 2.0;
            double rear = v.s - Config.VEH_LEN / 2.0;
            if (front > Config.STOP_S + 1e-6 && rear < v.exitS + 4.0) {
                return true;
            }
        }
        return false;
    }

    public void update(double dt, List<Vehicle> vehicles) {
        int capacity = laneCapacity();
        int[] counts = new int[4];

        for (int a = 0; a < 4; a++) {
            counts[a] = queuedCount(a, vehicles);
            waitTime[a] = (counts[a] > 0 && a != greenApproach) ? waitTime[a] + dt : 0.0;
        }

        if (greenApproach == -1) {
            if (isJunctionOccupied(vehicles)) {
                return;
            }

            int bestApproach = -1;
            double bestScore = 0.0;
            for (int a = 0; a < 4; a++) {
                if (counts[a] == 0) {
                    continue;
                }
                boolean nearCapacity = counts[a] >= Math.max(1, capacity - 1);
                double score = counts[a] + 0.6 * waitTime[a] + (nearCapacity ? 100.0 : 0.0);
                if (score > bestScore) {
                    bestScore = score;
                    bestApproach = a;
                }
            }

            if (bestApproach >= 0) {
                greenApproach = bestApproach;
                phaseTimer = 0.0;
                phaseDuration = Math.max(5.0, Math.min(20.0, 4.0 + 1.5 * counts[bestApproach]));
            }
        } else {
            phaseTimer += dt;
            boolean nearCapacity = counts[greenApproach] >= Math.max(1, capacity - 1);

            if (nearCapacity && phaseTimer > phaseDuration - 1.5) {
                phaseDuration = Math.min(25.0, phaseTimer + 3.0);
            }

            boolean canYield = counts[greenApproach] == 0 || (!nearCapacity && phaseTimer >= Config.MIN_GREEN);
            if (phaseTimer >= phaseDuration && canYield) {
                greenApproach = -1;
                phaseTimer = 0.0;
            }
        }
    }
}
