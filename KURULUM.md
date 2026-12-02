# Havalimanı Kayıp Eşya Takip ve Teslim Sistemi

Java Swing masaüstü uygulaması, PostgreSQL, BMT-311 Veri Tabanı Yönetim Sistemleri. Bir veya iki kişilik proje için hazırlanmıştır.

## Windows üzerinde çalıştırma

1. ZIP dosyasını bir klasöre çıkarın. Java 17 veya üstü ve PostgreSQL 16 veya üstü kullanın. Terminalde `java -version` ile sürümü görebilirsiniz.
2. pgAdmin'de daha önce oluşturduğunuz `havalimani_kayip_esya` veritabanını kullanın. Yeni kurulumda önce aynı adla boş bir veritabanı oluşturun.
3. `Baslat.bat` dosyasını çalıştırın. Java uygulaması ve PostgreSQL JDBC sürücüsü pakettedir.
4. Bağlantı ekranında pgAdmin'deki sunucu, port, veritabanı adı, PostgreSQL kullanıcı adı ve parolayı girin. Varsayılanlar localhost, 5432 ve postgres'tir. Bu yerel ders uygulamasında kurulum bağlantısının şemaya tablo ve yordam oluşturma yetkisi olmalıdır. Bağlantı bilgileri diske kaydedilmez.
5. Uygulama `sql/kurulum.sql` dosyasını tek işlemde uygular. Yedi tablo, paylaştığınız alan adlarıyla oluşturulur. Mevcut tablolar ve kayıtlar korunur. Aynı isimli prosedür ve trigger uygulama sürümüne güncellenir.
6. **Panel seçimi** ekranında Yolcu girişi veya Görevli girişi seçin. Her panelde kendi kayıt düğmesi bulunur. Görevli kaydı için 11 haneli ders demosu anahtarı **11111111111** girilir. Birden fazla görevli farklı e-posta adresleriyle kayıt olabilir. Önceden oluşturulan hesaplar aynı rol panelinden giriş yapar. Bu paylaşılan anahtar yerel ders demosu içindir.
7. Boş veritabanına on kategori ve on konum yüklenir. Mevcut veritabanında aynı adla kayıtlı kategoriler ve aynı terminal/konum çiftleri korunur. Teknik uygulama_gecisi tablosu ilk yüklemeyi işaretler. Sonraki açılışlarda silinen varsayılanlar tekrar eklenmez.


## Arayüzde kısa sunum

1. Görevli olarak girin. Sol menüde **Kategoriler** ve **Konumlar** altında hazır listeleri açın. CRUD gösterimi için deneme kaydı ekleyip düzenleyebilir ve silebilirsiniz.
2. Oturumu kapatıp yolcu olarak girin. **Bildirimlerim → Ekle** ile “Siyah kulaklık” bildirimi açın. Tanım alanına “Kutuda mavi etiket var” yazın. Bu yolcu yalnızca kendi bildirimlerini görür ve açık bildirimlerini düzenleyip silebilir.
3. Görevli olarak girip **Bulunan eşyalar → Ekle** ile aynı kategoride bir eşya girin. Bulunma tarihi kayıp tarihine eşit veya daha sonra olmalıdır. Bulunduğu konum farklı olabilir.
4. **Kayıp bildirimleri** sekmesinde bildirimi seçip **Eşleşme adaylarını gör** düğmesine basın. Ayırt edici özellikleri kontrol edin. Uygun adayı seçip gerekçeyi yazın. Arayüz, `CALL eslesmeyi_dogrula(...)` ile eşleşmeyi oluşturur. Bildirim ve eşya birlikte “Eslesti” durumuna geçer.
5. **Eşleşme ve teslim** ekranında satırı seçip **Teslimi kaydet** düğmesine basın. Teslim kaydının eklenmesi trigger'ı çalıştırır. Bildirim “Kapali”, bulunan eşya “Teslim edildi” olur. Eşleşme başına bir teslim kısıtı ikinci teslimi engeller.
6. **Raporlar** sekmesinde kategoriye göre açık bildirimleri, depodaki eşyaları, teslim bekleyenleri ve teslim edilenleri inceleyin. Yolcu paneline tekrar girerek bildirimin güncel durumunu gösterin.

## Ders isterlerinin karşılığı

| İster | Uygulama |
|---|---|
| Java ve PostgreSQL | Java Swing arayüzü, JDBC ile PostgreSQL bağlantısı |
| Kullanıcı girişi ve en az iki rol | Yolcu ve görevli için ayrı paneller |
| En az üç nesnede tam CRUD | Kategori, konum, bulunan eşya ve kayıp bildirimi için ekleme, listeleme, güncelleme ve silme |
| Stored procedure | Görevlinin doğruladığı aday için eşleşme oluşturma; satır kilitleri ve benzersiz anahtarlar ile çakışma kontrolü |
| Trigger | Teslim eklenince iki ilişkili kaydın durumunu aynı işlemde değiştirme |
| Normalizasyon | Varlıklar ve ilişkiler aşağıdaki yedi tabloda tutulur |
| Sorgulara arayüzden erişim | Eşya adına göre arama, eşleşme adayları, teslim listesi ve kategori özeti |

Geçmişi korumak için eşleşmiş bildirim veya eşya düzenlenemez ve silinemez. Kullanımdaki kategori ve konumların silinmesini yabancı anahtarlar engeller. Test için açık bildirimleri ve depoda bulunan eşleşmemiş eşyaları kullanın.

## Normalizasyon ve ilişkiler

- **1NF.** Her satır tek bir varlığı veya olayı gösterir. Ad, soyad, e-posta ve telefon ayrı alanlardadır. Bir bildirim tek bir eşyayı anlatır.
- **2NF.** Her tabloda tek sütunlu birincil anahtar vardır. Eşleşme ve teslimdeki alternatif benzersiz anahtarlar da tek sütunludur. Nitelikler ilgili anahtarın tamamına bağlıdır.
- **3NF.** Kullanıcı iletişim bilgileri yalnızca kullanici tablosunda, kategori adları kategori tablosunda, terminal ve konum adları konum tablosundadır. Bildirim ve bulunan eşya bunlara yabancı anahtarla bağlanır. Teslimde yolcu, bildirim ve eşya bilgilerini kopyalamak yerine eslesme_id tutulur.
- **Durum takibi.** Mevcut ERD'deki durum sütunları işlem aşamasını hızlı göstermek için saklanır. Eşleşme prosedürü ve teslim trigger'ı bu sütunları ilgili olaylarla aynı işlem içinde günceller.

| Tablo | İşlev |
|---|---|
| kullanici | Yolcu ve görevli hesapları |
| kategori | Eşya türleri |
| konum | Havalimanı terminal ve alanları |
| kayip_bildirimi | Yolcunun kayıp kaydı |
| bulunan_esya | Görevlinin depoya aldığı eşya |
| eslesme | Bir bildirim ile bir eşya arasında görevlinin onayladığı ilişki |
| teslim | Onaylanan eşleşme için tek teslim işlemi |

## Kaynak koddan derleme

Proje klasöründe Windows komut istemini açın. Derleme için JDK gerekir.

```bat
if not exist build mkdir build
javac --release 17 -encoding UTF-8 -d build src\*.java
jar cfe Havalimani.jar Havalimani -C build .
Baslat.bat
```

`src/Havalimani.java` ekranları ve işlemleri, `src/Db.java` parametreli JDBC sorgularını ve parola işlemlerini, `sql/kurulum.sql` ise tabloları, prosedürü ve trigger'ı içerir.

## Arayüz ve mevcut demo verileri

Baslat.bat dosyasını çıkarılan proje klasöründe çalıştırın. Tasarımda kullanılan 13 farklı havalimanı fotoğrafı ile Satoshi yazı tipleri assets klasöründedir. Yazı tipinin lisansı assets/fonts/FFL.txt dosyasındadır.

Bu sürüm havalimani_kayip_esya veritabanına ilk başarılı bağlantıda 30 Kasım tarihli 1 numaralı Kolye demo teslimini, eşleşmesini ve iki eşya kaydını birlikte kaldırır. Varsayılan on konumu tamamlar ve başka kayıtlarda kullanılmayan özel konumları temizler. Hesaplar ve kategoriler korunur. Bu temizlik bir kez uygulanır.
