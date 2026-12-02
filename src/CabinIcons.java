import java.awt.*;
import java.awt.geom.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicScrollBarUI;

final class CabinIcons {
    static Icon menu(int index){
        return new Icon(){
            public int getIconWidth(){return 20;}public int getIconHeight(){return 20;}
            public void paintIcon(Component c,Graphics original,int x,int y){
                Graphics2D g=(Graphics2D)original.create();TerminalTheme.quality(g);g.translate(x+1,y+1);g.setColor(c.getForeground());
                g.setStroke(new BasicStroke(1.5f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                switch(index){
                    case 0->{g.drawOval(1,1,11,11);g.drawLine(10,11,16,17);}
                    case 1->{g.drawRoundRect(1,5,15,11,3,3);g.drawRoundRect(5,2,7,4,2,2);g.drawLine(5,7,5,14);g.drawLine(12,7,12,14);}
                    case 2->{g.drawLine(1,5,15,5);g.drawLine(12,2,15,5);g.drawLine(15,5,12,8);g.drawLine(16,12,2,12);g.drawLine(2,12,5,9);g.drawLine(2,12,5,15);}
                    case 3->{for(int i:new int[]{1,10})for(int j:new int[]{1,10})g.drawRoundRect(i,j,6,6,2,2);}
                    case 4->{var p=new Path2D.Float();p.moveTo(8,17);p.curveTo(6,14,1,9,1,7);p.curveTo(1,-2,16,-2,16,7);p.curveTo(16,10,10,15,8,17);g.draw(p);g.drawOval(6,4,5,5);}
                    default->{g.drawLine(1,16,17,16);g.drawLine(4,12,4,8);g.drawLine(9,12,9,3);g.drawLine(14,12,14,6);}
                }g.dispose();
            }
        };
    }
    static void scroll(JScrollPane pane){
        JScrollBar bar=pane.getVerticalScrollBar();bar.setPreferredSize(new Dimension(9,0));bar.setUnitIncrement(22);
        bar.setUI(new BasicScrollBarUI(){
            protected void configureScrollBarColors(){thumbColor=TerminalTheme.BLUE;trackColor=TerminalTheme.INK;}
            protected JButton createDecreaseButton(int i){return blank();}
            protected JButton createIncreaseButton(int i){return blank();}
            JButton blank(){JButton b=new JButton();b.setPreferredSize(new Dimension(0,0));return b;}
            protected void paintThumb(Graphics graphics,JComponent c,Rectangle r){Graphics2D g=(Graphics2D)graphics.create();
                TerminalTheme.quality(g);g.setColor(thumbColor);g.fillRoundRect(r.x+2,r.y,r.width-4,r.height,5,5);g.dispose();}
        });
    }
}
