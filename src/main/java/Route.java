import java.awt.Color;

public enum Route {
    STRAIGHT(new Color(0x1E90FF)),   // blue
    LEFT(new Color(0xFF8C00)),       // orange
    RIGHT(new Color(0xFFD700));      // yellow

    final Color color;

    Route(Color color) { this.color = color; }
}