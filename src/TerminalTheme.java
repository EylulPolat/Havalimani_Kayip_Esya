import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.*;
import java.util.LinkedHashMap;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;

final class TerminalTheme {
    static final Color INK=new Color(0x231815),RED=new Color(0x4D0E12),SOIL=new Color(0x4A2E27),
        BLUE=new Color(0xA5BCD6),CREAM=new Color(0xF5EFC6),PAPER=new Color(0xF8F3E9);
    static Font regular,medium,bold;
    static void install(){
        try{regular=font("Regular");medium=font("Medium");bold=font("Bold");}
        catch(Exception ex){throw new IllegalStateException("Satoshi fontları okunamadı. ZIP dosyasını tamamen çıkarın.",ex);}
        var defaults=UIManager.getDefaults();
        for(Object key:defaults.keySet().toArray())if(key.toString().toLowerCase().endsWith("font"))
            UIManager.put(key,new FontUIResource(regular.deriveFont(15f)));
        for(String key:new String[]{"Label","Button","TextField","PasswordField","TextArea","ComboBox","Table","TableHeader","OptionPane","ToolTip"})
            UIManager.put(key+".font",new FontUIResource((key.equals("Button")?medium:regular).deriveFont(15f)));
        UIManager.put("Panel.background",SOIL);UIManager.put("OptionPane.background",SOIL);
        UIManager.put("OptionPane.messageForeground",PAPER);UIManager.put("Label.foreground",PAPER);
        UIManager.put("TextField.background",PAPER);UIManager.put("PasswordField.background",PAPER);
        UIManager.put("TextField.foreground",INK);UIManager.put("PasswordField.foreground",INK);
    }
    static Font font(String weight)throws Exception{
        Font f=Font.createFont(Font.TRUETYPE_FONT,new File("assets/fonts/Satoshi-"+weight+".otf"));
        GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(f);return f;
    }
    static String asset(String page){return switch(page){
        case "Veritabanı bağlantısı"->"FB406CKGL0Q";case "Havalimanı Kayıp Eşya Ofisi"->"RSYBi_1fhfM";
        case "Yolcu girişi"->"rf6ywHVkrlY";case "Görevli girişi"->"hnRS8SlQxxw";
        case "Yolcu kaydı"->"bMIlyKZHKMY";case "Görevli kaydı"->"18735770";
        case "Bildirimlerim"->"jVvtCCycgcQ";case "Kayıp bildirimleri"->"jbQvJx2EWnU";
        case "Bulunan eşyalar"->"23522837";case "Eşleşme ve teslim"->"34558328";
        case "Kategoriler"->"qUfecpBw5b8";case "Konumlar"->"UYiesSO4FiM";case "Raporlar"->"28809221";
        default->throw new IllegalArgumentException(page);};}
    record Frames(BufferedImage sharp,BufferedImage soft){}
    static final LinkedHashMap<String,Frames> cache=new LinkedHashMap<>(8,.75f,true);
    static Frames photo(String key){
        if(cache.containsKey(key))return cache.get(key);
        try{
            BufferedImage raw=ImageIO.read(new File("assets/scenes/"+key+".jpg"));
            int w=Math.max(1,raw.getWidth()/9),h=Math.max(1,raw.getHeight()/9);
            BufferedImage small=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);Graphics2D g=small.createGraphics();
            quality(g);g.drawImage(raw,0,0,w,h,null);g.dispose();
            float[] kernel=new float[25];java.util.Arrays.fill(kernel,1f/25);
            Frames f=new Frames(raw,new ConvolveOp(new Kernel(5,5,kernel),ConvolveOp.EDGE_NO_OP,null).filter(small,null));
            if(cache.size()>=4)cache.remove(cache.keySet().iterator().next());cache.put(key,f);return f;
        }catch(IOException ex){throw new IllegalStateException("Ekran fotoğrafı okunamadı: "+key,ex);}
    }
    static void quality(Graphics2D g){g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);}
    static void cover(Graphics2D g,BufferedImage img,int w,int h){
        double ratio=Math.max((double)w/img.getWidth(),(double)h/img.getHeight());
        int iw=(int)Math.ceil(img.getWidth()*ratio),ih=(int)Math.ceil(img.getHeight()*ratio);
        g.drawImage(img,(w-iw)/2,(h-ih)/2,iw,ih,null);
    }
    static Color tint(Color c,int alpha){return new Color(c.getRed(),c.getGreen(),c.getBlue(),alpha);}
    static class Scene extends JPanel{
        Frames frames;
        Scene(String page){super(new BorderLayout());change(page);}
        void change(String page){frames=photo(asset(page));repaint();}
        protected void paintComponent(Graphics original){
            Graphics2D g=(Graphics2D)original.create();quality(g);cover(g,frames.sharp(),getWidth(),getHeight());
            g.setPaint(new GradientPaint(0,0,tint(INK,28),0,getHeight(),tint(INK,132)));g.fillRect(0,0,getWidth(),getHeight());g.dispose();
        }
    }
    static class Glass extends JPanel{
        final Color tone; final int opacity,radius;
        Glass(LayoutManager layout,Color tone,int opacity,int radius){super(layout);this.tone=tone;this.opacity=opacity;this.radius=radius;setOpaque(false);}
        protected void paintComponent(Graphics original){
            Graphics2D g=(Graphics2D)original.create();quality(g);
            Shape shape=new RoundRectangle2D.Float(0,0,getWidth()-1,getHeight()-1,radius,radius);g.clip(shape);
            Scene scene=(Scene)SwingUtilities.getAncestorOfClass(Scene.class,this);
            if(scene!=null){
                Point pos=SwingUtilities.convertPoint(this,0,0,scene);g.translate(-pos.x,-pos.y);
                cover(g,scene.frames.soft(),scene.getWidth(),scene.getHeight());g.translate(pos.x,pos.y);
            }
            g.setPaint(new GradientPaint(0,0,tint(tone,opacity),0,getHeight(),tint(tone,Math.min(255,opacity+22))));
            g.fill(shape);g.setColor(tint(CREAM,64));g.draw(shape);g.dispose();
        }
    }
    static class Pill extends JButton{
        Pill(String s){super(s);setFont(medium.deriveFont(15f));setRolloverEnabled(true);}
        protected void paintComponent(Graphics original){
            Graphics2D g=(Graphics2D)original.create();quality(g);int w=getWidth()-2,h=getHeight()-2;
            Color c=getBackground();g.setColor(getModel().isPressed()?c.darker():c);
            g.fillRoundRect(1,1,w,h,18,18);
            if(getModel().isRollover()){g.setColor(tint(BLUE,54));g.fillRoundRect(1,1,w,h,18,18);}
            g.setColor(hasFocus()?BLUE:tint(CREAM,85));g.drawRoundRect(1,1,w-1,h-1,18,18);
            g.dispose();super.paintComponent(original);
        }
    }
    static JButton style(JButton b,boolean active){
        b.setBackground(active?CREAM:SOIL);b.setForeground(active?INK:PAPER);b.setContentAreaFilled(false);b.setOpaque(false);
        b.setBorder(new EmptyBorder(9,14,9,14));b.setFocusPainted(false);b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));return b;
    }
    static BufferedImage snapshot(Component c){
        if(c==null||!c.isShowing()||c.getWidth()<1||c.getHeight()<1)return null;
        BufferedImage img=new BufferedImage(c.getWidth(),c.getHeight(),BufferedImage.TYPE_INT_RGB);
        Graphics2D g=img.createGraphics();c.printAll(g);g.dispose();return img;
    }
    static class Fade extends JPanel{
        float progress=1;BufferedImage previous;Timer timer;
        Fade(LayoutManager l){super(l);setOpaque(false);}
        void enter(BufferedImage old){
            if(timer!=null)timer.stop();previous=old;if(old==null){progress=1;return;}
            long start=System.nanoTime();progress=0;
            timer=new Timer(16,e->{double t=Math.min(1,(System.nanoTime()-start)/360_000_000.0);
                progress=(float)(1-Math.pow(1-t,3));if(t==1){previous=null;((Timer)e.getSource()).stop();}repaint();});timer.start();
        }
        public void paint(Graphics original){
            super.paint(original);if(previous==null)return;
            Graphics2D g=(Graphics2D)original.create();quality(g);g.setComposite(AlphaComposite.SrcOver.derive(1-progress));
            int extra=(int)(getWidth()*.025*progress);g.drawImage(previous,-extra-(int)(14*progress),-extra/2,getWidth()+2*extra,getHeight()+extra,null);g.dispose();
        }
    }
    static class Cell extends DefaultTableCellRenderer{
        final boolean header;
        Cell(boolean header){this.header=header;}
        public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,boolean focus,int row,int col){
            super.getTableCellRendererComponent(t,value,selected,focus,row,col);
            setFont((header?bold:regular).deriveFont(header?14f:15f));
            setBorder(new EmptyBorder(0,9,0,9));setOpaque(true);
            setBackground(header?SOIL:selected?BLUE:row%2==0?new Color(52,37,33):new Color(61,43,38));
            setForeground(selected&&!header?INK:header?CREAM:PAPER);setToolTipText(value==null?null:value.toString());return this;
        }
    }
}
