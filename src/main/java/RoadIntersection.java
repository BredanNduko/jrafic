import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

public class RoadIntersection extends JPanel {

    static final int SIZE = 800, C = SIZE / 2;   // window size and centre point
    static final int HALF = 40;                  // half the road width (two 40px lanes)

    RoadIntersection() {
        setPreferredSize(new Dimension(SIZE, SIZE));
        setFocusable(true);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) System.exit(0);
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;

        // grass
        g.setColor(new Color(0x3b7d3b));
        g.fillRect(0, 0, SIZE, SIZE);

        // two roads crossing in the middle
        g.setColor(new Color(0x444444));
        g.fillRect(0, C - HALF, SIZE, 2 * HALF);    // horizontal
        g.fillRect(C - HALF, 0, 2 * HALF, SIZE);    // vertical

        // dashed centre lines, stopping at the junction box
        g.setColor(new Color(0xFFD700));
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10, new float[]{14, 10}, 0));
        g.drawLine(0, C, C - HALF, C);
        g.drawLine(C + HALF, C, SIZE, C);
        g.drawLine(C, 0, C, C - HALF);
        g.drawLine(C, C + HALF, C, SIZE);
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