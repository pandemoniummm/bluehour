package bluehour.engine;

import java.awt.Color;
import java.awt.Graphics;
import javax.swing.JPanel;

// Gamewindow 안의 내용물을 그린다.
public class GamePanel extends JPanel {
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, getWidth(), getHeight());
    }
}
