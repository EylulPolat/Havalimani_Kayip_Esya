import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Locale;
import java.util.List;
import java.util.ArrayList;

public class Havalimani extends JFrame {
    Db db;
    int user;
    boolean staff;
    String name;
    final Color navy=new Color(23,54,73);
    interface Action { void run() throws Exception; }
    record Choice(int id,String label) { public String toString(){return label;} }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(()->{
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch(Exception ignored) {}
            TerminalTheme.install();
            var app=new Havalimani();
            app.connectScreen();
            app.setVisible(true);
        });
    }
    Havalimani(){
        super("Havalimanı | Kayıp Eşya Ofisi");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1190,735); setMinimumSize(new Dimension(940,650)); setLocationRelativeTo(null);
    }
    void safe(Action a){
        try { a.run(); }
        catch(Exception ex) {
            String msg=ex.getMessage();
            if(ex instanceof SQLException s) {
                String state=String.valueOf(s.getSQLState());
                msg=switch(state) {
                    case "23503" -> "Bu kayıt başka bir işlemde kullanılıyor. Bağlı kayıtları kontrol edin.";
                    case "23505" -> "Bu bilgi daha önce kaydedilmiş. Listeyi yenileyip tekrar kontrol edin.";
                    case "22001" -> "Girilen metin, alanın karakter sınırını aşıyor.";
                    case "3D000" -> "Veritabanı bulunamadı. pgAdmin'de veritabanını oluşturup adını kontrol edin.";
                    case "28P01" -> "PostgreSQL kullanıcı adı veya parolası hatalı.";
                    default -> msg;
                };
            }
            JOptionPane.showMessageDialog(this,msg,"İşlem tamamlanamadı",JOptionPane.WARNING_MESSAGE);
        }
    }
    JButton button(String text,Action a){
        JButton b=new TerminalTheme.Pill(text); b.addActionListener(e->safe(a)); return TerminalTheme.style(b,false);
    }
    JPanel fields(Object... pairs){
        JPanel p=new JPanel(new GridLayout(0,2,10,12)); p.setBorder(new EmptyBorder(12,16,12,16));
        p.setOpaque(false);
        for(int i=0;i<pairs.length;i+=2){p.add(new JLabel((String)pairs[i]));Component control=(Component)pairs[i+1]; if(control instanceof JTextField field){field.setFont(TerminalTheme.regular.deriveFont(15f));field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(TerminalTheme.BLUE),new EmptyBorder(5,8,5,8)));}p.add(control);}
        return p;
    }
    void shell(String title,String sub,JComponent center,JComponent right){
        var previous=TerminalTheme.snapshot(getContentPane());
        var root=new TerminalTheme.Fade(new BorderLayout());
        if(Boolean.TRUE.equals(center.getClientProperty("workspace"))){root.add(center);}
        else{
            var scene=new TerminalTheme.Scene(title);
            var sheet=new TerminalTheme.Glass(new BorderLayout(0,18),TerminalTheme.RED,174,32);
            sheet.setPreferredSize(new Dimension(480,0));sheet.setBorder(new EmptyBorder(26,28,26,28));
            var top=new JPanel(new BorderLayout());top.setOpaque(false);
            top.add(caption("Kayıp Eşya Ofisi",TerminalTheme.bold,20,TerminalTheme.CREAM));
            if(right!=null)top.add(right,BorderLayout.EAST);sheet.add(top,BorderLayout.NORTH);
            JPanel stack=new JPanel();stack.setOpaque(false);stack.setLayout(new BoxLayout(stack,BoxLayout.Y_AXIS));
            var heading=caption(title.equals("Havalimanı Kayıp Eşya Ofisi")?"Panel seçimi":title,TerminalTheme.bold,38,TerminalTheme.PAPER);
            stack.add(heading);stack.add(Box.createVerticalStrut(12));
            var line=new JSeparator();line.setForeground(TerminalTheme.BLUE);line.setMaximumSize(new Dimension(52,2));line.setAlignmentX(0);
            stack.add(line);stack.add(Box.createVerticalStrut(22));center.setAlignmentX(0);stack.add(center);
            var holder=new JPanel(new GridBagLayout());holder.setOpaque(false);holder.add(stack);sheet.add(holder);
            scene.setBorder(new EmptyBorder(18,18,18,18));scene.add(sheet,BorderLayout.WEST);root.add(scene);
        }
        setContentPane(root);revalidate();repaint();root.enter(previous);
    }
    JLabel caption(String text,Font face,int size,Color color){
        JLabel label=new JLabel(text);label.setFont(face.deriveFont((float)size));label.setForeground(color);label.setAlignmentX(0);return label;
    }
    JPanel card(JPanel form,JButton... buttons){
        JPanel body=new JPanel(new BorderLayout(0,18));body.setOpaque(false);
        form.setBorder(new EmptyBorder(0,0,0,0));form.setPreferredSize(new Dimension(413,form.getPreferredSize().height));
        for(Component child:form.getComponents())if(child instanceof JLabel label){label.setForeground(Color.WHITE);}
        body.add(form);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT,4,0));actions.setOpaque(false);
        for(var b:buttons)actions.add(b);
        if(buttons.length>0){buttons[0].setBackground(TerminalTheme.CREAM);buttons[0].setForeground(TerminalTheme.INK);}
        body.add(actions,BorderLayout.SOUTH);return body;
    }
    boolean form(String title,JPanel fields){
        return JOptionPane.showConfirmDialog(this,fields,title,JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION;
    }
    String required(JTextField f){
        String v=f.getText().strip(); if(v.isEmpty())throw new IllegalArgumentException("Zorunlu alanları doldurun.");return v;
    }
    void connectScreen(){
        var host=new JTextField("localhost",20);var port=new JTextField("5432");
        var base=new JTextField("havalimani_kayip_esya");var login=new JTextField("postgres");var pw=new JPasswordField();
        var connect=button("Veritabanına bağlan",()->{
            String url="jdbc:postgresql://"+required(host)+":"+Integer.parseInt(required(port))+"/"+required(base)+"?connectTimeout=6";
            Connection c=DriverManager.getConnection(url,required(login),new String(pw.getPassword()));
            try {
                c.setAutoCommit(false);
                try(var st=c.createStatement()){
                    st.execute("SET search_path TO public");
                    st.execute(Files.readString(Path.of("sql","kurulum.sql")));
                }
                c.commit();c.setAutoCommit(true);db=new Db(c);
            } catch(Exception ex){c.close();throw ex;}
            pw.setText("");loginScreen();
        });
        shell("Veritabanı bağlantısı","PostgreSQL bağlantı bilgileri",card(fields("Sunucu",host,"Port",port,"Veritabanı",base,"PostgreSQL kullanıcısı",login,"PostgreSQL parolası",pw),connect),null);
    }
    void loginScreen(){
        getRootPane().setDefaultButton(null);
        JPanel routes=new JPanel(new GridLayout(2,1,0,16));routes.setOpaque(false);
        for(boolean officer:new boolean[]{false,true}){
            JPanel box=new JPanel(new BorderLayout(0,8));box.setOpaque(false);
            box.add(caption(officer?"Bulunan eşya, eşleştirme ve teslim":"Kayıp bildirimi ve durum takibi",TerminalTheme.regular,15,Color.WHITE),BorderLayout.NORTH);
            JButton go=button(officer?"Görevli girişi":"Yolcu girişi",()->auth(officer,false));
            go.setBackground(officer?TerminalTheme.BLUE:TerminalTheme.CREAM);go.setForeground(TerminalTheme.INK);go.setHorizontalAlignment(SwingConstants.LEFT);
            go.setPreferredSize(new Dimension(358,46));box.add(go);routes.add(box);
        }
        shell("Havalimanı Kayıp Eşya Ofisi","",routes,null);
    }
    void auth(boolean officer,boolean signup){
        String role=officer?"Gorevli":"Yolcu",label=officer?"Görevli":"Yolcu";
        var first=new JTextField(21);var last=new JTextField();var mail=new JTextField(21);var phone=new JTextField();
        var pass=new JPasswordField();var key=new JPasswordField();
        var inputs=new ArrayList<Object>();
        if(signup)inputs.addAll(List.of("Ad",first,"Soyad",last,"Telefon (isteğe bağlı)",phone));
        inputs.addAll(List.of("E-posta",mail,signup?"Parola (en az 8 karakter)":"Parola",pass));
        if(officer&&signup)inputs.addAll(List.of("Güvenlik anahtarı (11 hane)",key));
        JButton submit=button(signup?"Hesap oluştur":"Giriş yap",()->{
            String email=required(mail).toLowerCase(Locale.ROOT);
            char[] pw=pass.getPassword();
            try{
                if(signup){
                    if(!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))throw new IllegalArgumentException("Geçerli bir e-posta girin.");
                    if(pw.length<8)throw new IllegalArgumentException("Parola en az 8 karakter olmalı.");
                    String ad=required(first),soyad=required(last),tel=phone.getText().strip();
                    if(officer){
                        char[] secret=key.getPassword();
                        try {
                            if(secret.length!=11)throw new IllegalArgumentException("Güvenlik anahtarı 11 rakam olmalı.");
                            db.change("CALL gorevli_kaydet(?,?,?,?,?,?)",ad,soyad,email,tel,Db.hash(pw),new String(secret));
                        } finally {Arrays.fill(secret,'\0');key.setText("");}
                    }else db.change("INSERT INTO kullanici(ad,soyad,eposta,telefon,parola_hash,rol) VALUES(?,?,?,?,?,'Yolcu')",ad,soyad,email,tel,Db.hash(pw));
                    JOptionPane.showMessageDialog(this,"Hesabınız oluşturuldu. Giriş yapabilirsiniz.");auth(officer,false);
                }else{
                    var rows=db.rows("SELECT kullanici_id,ad,soyad,parola_hash FROM kullanici WHERE eposta=? AND rol=?",email,role);
                    if(rows.isEmpty()||!Db.matches(pw,(String)rows.get(0)[3]))throw new IllegalArgumentException("Bu panel için e-posta veya parola hatalı.");
                    var r=rows.get(0);user=(int)r[0];name=r[1]+" "+r[2];staff=officer;dashboard();
                }
            }finally{Arrays.fill(pw,'\0');}
        });
        shell(label+(signup?" kaydı":" girişi"),"Havalimanı Kayıp Eşya Ofisi",
            card(fields(inputs.toArray()),submit,button(signup?"Girişe dön":label+" kaydı",()->auth(officer,!signup))),
            button("Panel seçimi",this::loginScreen));
        getRootPane().setDefaultButton(submit);
    }
    class Grid extends JPanel {
        DefaultTableModel model;
        JTable table;
        JPanel bar=new JPanel(new FlowLayout(FlowLayout.LEFT));
        Action refresh;
        Grid(String... headers){
            super(new BorderLayout());setBorder(new EmptyBorder(6,10,10,10));
            model=new DefaultTableModel(headers,0){public boolean isCellEditable(int r,int c){return false;}};
            table=new JTable(model);table.setAutoCreateRowSorter(true);table.setRowHeight(36);table.setShowVerticalLines(false);
            table.setGridColor(TerminalTheme.SOIL);table.setShowHorizontalLines(false);
            table.setIntercellSpacing(new Dimension(0,0));table.setFillsViewportHeight(false);table.setRowHeight(39);
            table.setDefaultRenderer(Object.class,new TerminalTheme.Cell(false));
            table.getTableHeader().setDefaultRenderer(new TerminalTheme.Cell(true));
            table.getTableHeader().setBackground(TerminalTheme.SOIL);table.getTableHeader().setReorderingAllowed(false);
            table.getTableHeader().setPreferredSize(new Dimension(0,38));bar.setOpaque(false);setOpaque(false);
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            add(bar,BorderLayout.NORTH);var scroll=new JScrollPane(table);CabinIcons.scroll(scroll);scroll.setOpaque(false);scroll.getViewport().setOpaque(false);
            scroll.setBorder(BorderFactory.createEmptyBorder());add(scroll);
            totals=caption("",TerminalTheme.medium,13,TerminalTheme.BLUE);totals.setBorder(new EmptyBorder(9,8,3,8));add(totals,BorderLayout.SOUTH);
        }
        JLabel totals;
        void fill(List<Object[]> rows){model.setRowCount(0);for(var row:rows)model.addRow(row);totals.setText(rows.size()+" kayıt");}
        int id(){int r=table.getSelectedRow();if(r<0)throw new IllegalArgumentException("Önce listeden bir satır seçin.");
            return (int)model.getValueAt(table.convertRowIndexToModel(r),0);}
        void action(String label,Action a){bar.add(button(label,()->{a.run();refresh.run();}));}
    }
    void dashboard() throws Exception{
        getRootPane().setDefaultButton(null);
        String[] titles=staff?new String[]{"Kayıp bildirimleri","Bulunan eşyalar","Eşleşme ve teslim","Kategoriler","Konumlar","Raporlar"}:new String[]{"Bildirimlerim"};
        Grid[] views=staff?new Grid[]{items(false),items(true),matches(),catalog(false),catalog(true),reports()}:new Grid[]{items(false)};
        TerminalTheme.Scene scene=new TerminalTheme.Scene(titles[0]);scene.setBorder(new EmptyBorder(16,16,16,16));
        JPanel nav=new JPanel(new GridLayout(0,1,0,7));nav.setOpaque(false);
        JPanel rail=new TerminalTheme.Glass(new BorderLayout(0,20),TerminalTheme.RED,183,28);
        rail.setBorder(new EmptyBorder(24,14,18,14));rail.setPreferredSize(new Dimension(202,0));
        var railTop=new JPanel(new BorderLayout(0,28));railTop.setOpaque(false);
        railTop.add(caption(staff?"Görevli paneli":"Yolcu paneli",TerminalTheme.bold,24,TerminalTheme.CREAM),BorderLayout.NORTH);
        railTop.add(nav);rail.add(railTop,BorderLayout.NORTH);
        var account=new JPanel(new GridLayout(0,1,0,8));account.setOpaque(false);
        account.add(caption(name,TerminalTheme.medium,15,TerminalTheme.PAPER));
        account.add(button("Oturumu kapat",()->{user=0;staff=false;loginScreen();}));rail.add(account,BorderLayout.SOUTH);
        JPanel content=new JPanel(new BorderLayout(0,14));content.setOpaque(false);content.setBorder(new EmptyBorder(28,22,0,0));
        var head=new TerminalTheme.Glass(new GridLayout(0,1),TerminalTheme.INK,115,24);head.setBorder(new EmptyBorder(10,20,12,20));
        head.add(caption("Havalimanı  /  Kayıp Eşya Ofisi",TerminalTheme.medium,14,TerminalTheme.CREAM));
        JLabel title=caption(titles[0],TerminalTheme.bold,36,TerminalTheme.PAPER);head.add(title);content.add(head,BorderLayout.NORTH);
        JPanel body=new JPanel(new BorderLayout());body.setOpaque(false);body.setBorder(new EmptyBorder(50,0,0,0));
        var glass=new TerminalTheme.Glass(new BorderLayout(),TerminalTheme.INK,163,26);
        glass.setBorder(new EmptyBorder(10,6,9,6));
        var pages=new JPanel(new CardLayout());pages.setOpaque(false);glass.add(pages);body.add(glass);content.add(body);
        TerminalTheme.Fade transition=new TerminalTheme.Fade(new BorderLayout());transition.add(scene);
        JButton[] links=new JButton[titles.length];
        for(int i=0;i<titles.length;i++){
            int index=i;pages.add(views[i],titles[i]);links[i]=button(titles[i],()->{
                var old=TerminalTheme.snapshot(transition);views[index].refresh.run();
                scene.change(titles[index]);((CardLayout)pages.getLayout()).show(pages,titles[index]);title.setText(titles[index]);
                for(int j=0;j<links.length;j++)TerminalTheme.style(links[j],j==index);transition.enter(old);
            });links[i].setIcon(CabinIcons.menu(i));links[i].setIconTextGap(10);links[i].setHorizontalAlignment(SwingConstants.LEFT);nav.add(links[i]);
        }
        views[0].refresh.run();TerminalTheme.style(links[0],true);
        scene.add(rail,BorderLayout.WEST);scene.add(content);
        transition.putClientProperty("workspace",true);
        shell("Kayıp eşya ofisi","",transition,null);
    }
    boolean confirmDelete(){return JOptionPane.showConfirmDialog(this,"Seçilen kayıt silinsin mi?","Silme onayı",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION;}
    void changed(int n){if(n!=1)throw new IllegalArgumentException("Kayıt değişmiş veya artık bu işleme uygun değil. Listeyi yenileyin.");}
    Grid catalog(boolean loc){
        String table=loc?"konum":"kategori", key=table+"_id";
        Grid g=loc?new Grid("No","Terminal","Konum"):new Grid("No","Kategori");
        String cols=loc?"terminal,konum_adi":"kategori_adi";
        g.refresh=()->g.fill(db.rows("SELECT "+key+","+cols+" FROM "+table+" ORDER BY "+cols));
        for(boolean edit:new boolean[]{false,true})g.action(edit?"Güncelle":"Ekle",()->{
            int id=edit?g.id():0;var a=new JTextField(22);var b=new JTextField(22);
            if(edit){
                var old=db.rows("SELECT "+cols+" FROM "+table+" WHERE "+key+"=?",id);
                if(old.isEmpty()){changed(0);return;} a.setText(old.get(0)[0].toString());
                if(loc)b.setText(old.get(0)[1].toString());
            }
            if(!form(loc?"Havalimanı konumu":"Eşya kategorisi",loc?fields("Terminal",a,"Konum",b):fields("Kategori",a)))return;
            if(loc){
                if(edit)changed(db.change("UPDATE konum SET terminal=?,konum_adi=? WHERE konum_id=?",required(a),required(b),id));
                else db.change("INSERT INTO konum(terminal,konum_adi) VALUES(?,?)",required(a),required(b));
            }else{
                if(edit)changed(db.change("UPDATE kategori SET kategori_adi=? WHERE kategori_id=?",required(a),id));
                else db.change("INSERT INTO kategori(kategori_adi) VALUES(?)",required(a));
            }
        });
        g.action("Sil",()->{int id=g.id();if(confirmDelete())changed(db.change("DELETE FROM "+table+" WHERE "+key+"=?",id));});
        g.action("Yenile",()->{});return g;
    }
    JComboBox<Choice> choices(String sql,Object... params)throws Exception{
        var box=new JComboBox<Choice>();for(var r:db.rows(sql,params))box.addItem(new Choice((int)r[0],r[1].toString()));return box;
    }
    int selected(JComboBox<Choice> box){
        var c=(Choice)box.getSelectedItem();if(c==null)throw new IllegalArgumentException("Listeden bir değer seçin.");return c.id();
    }
    void select(JComboBox<Choice> box,int id){for(int i=0;i<box.getItemCount();i++)if(box.getItemAt(i).id()==id){box.setSelectedIndex(i);return;}}
    Grid items(boolean found){
        Grid g=new Grid("No","Eşya","Kategori","Konum","Tarih","Durum","Açıklama");
        String t=found?"bulunan_esya":"kayip_bildirimi", key=found?"esya_id":"bildirim_id";
        String place=found?"bulunma_konum_id":"kayip_konum_id",date=found?"bulunma_tarihi":"kayip_tarihi";
        String guard=found?"durum='Depoda'":"durum='Acik' AND yolcu_id=?";
        var search=new JTextField(12);g.bar.add(new JLabel("Eşya ara"));g.bar.add(search);
        g.refresh=()->{
            String sql="SELECT i."+key+",i.esya_adi,c.kategori_adi,k.terminal||' / '||k.konum_adi,i."+date+",i.durum,i.aciklama FROM "+t+" i JOIN kategori c USING(kategori_id) JOIN konum k ON k.konum_id=i."+place+" WHERE i.esya_adi ILIKE ? ";
            String pattern="%"+search.getText().strip()+"%";
            g.fill(staff?db.rows(sql+"ORDER BY 1 DESC",pattern):db.rows(sql+"AND i.yolcu_id=? ORDER BY 1 DESC",pattern,user));
        };
        search.addActionListener(e->safe(g.refresh));g.action("Ara / yenile",()->{});
        if(found||!staff){
            for(boolean edit:new boolean[]{false,true})g.action(edit?"Güncelle":"Ekle",()->{
                int id=edit?g.id():0;
                var cat=choices("SELECT kategori_id,kategori_adi FROM kategori ORDER BY 2");
                var loc=choices("SELECT konum_id,terminal||' / '||konum_adi FROM konum ORDER BY 2");
                if(cat.getItemCount()==0||loc.getItemCount()==0)throw new IllegalArgumentException("Görevli panelinden önce bir kategori ve bir konum ekleyin.");
                var title=new JTextField(24);var detail=new JTextField(24);var day=new JTextField(LocalDate.now().toString());
                if(edit){
                    String q="SELECT esya_adi,aciklama,"+date+",kategori_id,"+place+" FROM "+t+" WHERE "+key+"=? AND "+guard;
                    var old=found?db.rows(q,id):db.rows(q,id,user);
                    if(old.isEmpty()){changed(0);return;}
                    var r=old.get(0);title.setText(r[0].toString());detail.setText(r[1].toString());day.setText(r[2].toString());select(cat,(int)r[3]);select(loc,(int)r[4]);
                }
                if(!form(found?"Bulunan eşya kaydı":"Kayıp bildirimi",fields("Eşya adı",title,"Ayırt edici özellikler",detail,"Kategori",cat,"Konum",loc,"Tarih (YYYY-AA-GG)",day)))return;
                LocalDate d;
                try{d=LocalDate.parse(required(day));}catch(java.time.format.DateTimeParseException e){throw new IllegalArgumentException("Tarihi 2026-11-30 biçiminde girin.");}
                if(d.isAfter(LocalDate.now()))throw new IllegalArgumentException("Gelecek tarihli kayıt açılamaz.");
                if(edit){
                    String q="UPDATE "+t+" SET esya_adi=?,aciklama=?,"+date+"=?,kategori_id=?,"+place+"=? WHERE "+key+"=? AND "+guard;
                    var args=new ArrayList<Object>(List.of(required(title),required(detail),d,selected(cat),selected(loc),id));
                    if(!found)args.add(user);changed(db.change(q,args.toArray()));
                }else db.change("INSERT INTO "+t+"(esya_adi,aciklama,"+date+",kategori_id,"+place+","+(found?"kaydeden_gorevli_id":"yolcu_id")+") VALUES(?,?,?,?,?,?)",
                    required(title),required(detail),d,selected(cat),selected(loc),user);
            });
            g.action("Sil",()->{
                int id=g.id();if(!confirmDelete())return;
                String q="DELETE FROM "+t+" WHERE "+key+"=? AND "+guard;
                changed(found?db.change(q,id):db.change(q,id,user));
            });
        }else g.action("Eşleşme adaylarını gör",()->verify(g.id()));
        return g;
    }
    void verify(int bid)throws Exception{
        var candidates=choices("""
            SELECT e.esya_id,concat('#',e.esya_id,' · ',e.esya_adi,' · ',e.bulunma_tarihi,' · ',k.konum_adi,' · ',e.aciklama)
            FROM kayip_bildirimi b JOIN bulunan_esya e ON e.kategori_id=b.kategori_id
            JOIN konum k ON k.konum_id=e.bulunma_konum_id
            WHERE b.bildirim_id=? AND b.durum='Acik' AND e.durum='Depoda' AND e.bulunma_tarihi>=b.kayip_tarihi
            ORDER BY e.bulunma_tarihi,e.esya_id
            """,bid);
        if(candidates.getItemCount()==0){JOptionPane.showMessageDialog(this,"Bu bildirim için uygun aday bulunamadı.");return;}
        var note=new JTextField(24);
        if(form("Eşyayı doğrula",fields("Bulunan eşya",candidates,"Doğrulama gerekçesi",note)))
            db.change("CALL eslesmeyi_dogrula(?,?,?,?)",bid,selected(candidates),user,required(note));
    }
    Grid matches(){
        var g=new Grid("Eşleşme","Bildirim","Bulunan eşya","Yolcu","Doğrulayan","Gerekçe","Durum","Teslim zamanı");
        g.refresh=()->g.fill(db.rows("""
            SELECT m.eslesme_id,b.esya_adi,e.esya_adi,u.ad||' '||u.soyad,v.ad||' '||v.soyad,m.dogrulama_notu,e.durum,t.teslim_zamani
            FROM eslesme m JOIN kayip_bildirimi b USING(bildirim_id) JOIN bulunan_esya e USING(esya_id)
            JOIN kullanici u ON u.kullanici_id=b.yolcu_id JOIN kullanici v ON v.kullanici_id=m.dogrulayan_gorevli_id
            LEFT JOIN teslim t USING(eslesme_id) ORDER BY m.eslesme_id DESC
            """));
        g.action("Teslimi kaydet",()->{
            int id=g.id();var note=new JTextField(22);
            if(form("Yolcuya teslimi onayla",fields("Teslim notu (isteğe bağlı)",note)))
                db.change("INSERT INTO teslim(eslesme_id,teslim_eden_gorevli_id,teslim_notu) VALUES(?,?,?)",id,user,note.getText().strip());
        });g.action("Yenile",()->{});return g;
    }
    Grid reports(){
        var g=new Grid("Kategori","Açık bildirim","Depoda","Teslim bekliyor","Teslim edildi");
        g.refresh=()->g.fill(db.rows("""
            SELECT k.kategori_adi,
            (SELECT count(*) FROM kayip_bildirimi b WHERE b.kategori_id=k.kategori_id AND b.durum='Acik'),
            (SELECT count(*) FROM bulunan_esya e WHERE e.kategori_id=k.kategori_id AND e.durum='Depoda'),
            (SELECT count(*) FROM bulunan_esya e WHERE e.kategori_id=k.kategori_id AND e.durum='Eslesti'),
            (SELECT count(*) FROM bulunan_esya e WHERE e.kategori_id=k.kategori_id AND e.durum='Teslim edildi')
            FROM kategori k ORDER BY k.kategori_adi
            """));g.action("Kategori özetini yenile",()->{});return g;
    }
}
