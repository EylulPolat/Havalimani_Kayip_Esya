-- PostgreSQL 16+. Mevcut proje tablolarını ve verilerini korur.
CREATE TABLE IF NOT EXISTS kullanici (
 kullanici_id serial PRIMARY KEY, ad varchar(50) NOT NULL, soyad varchar(50) NOT NULL,
 eposta varchar(100) NOT NULL UNIQUE, parola_hash varchar(255) NOT NULL,
 telefon varchar(20), rol varchar(10) NOT NULL CHECK (rol IN ('Yolcu','Gorevli'))
);
CREATE TABLE IF NOT EXISTS kategori (
 kategori_id serial PRIMARY KEY, kategori_adi varchar(50) NOT NULL UNIQUE
);
CREATE TABLE IF NOT EXISTS konum (
 konum_id serial PRIMARY KEY, terminal varchar(50) NOT NULL, konum_adi varchar(100) NOT NULL,
 UNIQUE(terminal,konum_adi)
);
CREATE TABLE IF NOT EXISTS kayip_bildirimi (
 bildirim_id serial PRIMARY KEY, yolcu_id int NOT NULL REFERENCES kullanici,
 kategori_id int NOT NULL REFERENCES kategori, kayip_konum_id int NOT NULL REFERENCES konum,
 esya_adi varchar(100) NOT NULL, aciklama text NOT NULL, kayip_tarihi date NOT NULL,
 bildirim_zamani timestamp NOT NULL DEFAULT current_timestamp,
 durum varchar(20) NOT NULL DEFAULT 'Acik' CHECK(durum IN ('Acik','Eslesti','Kapali'))
);
CREATE TABLE IF NOT EXISTS bulunan_esya (
 esya_id serial PRIMARY KEY, kaydeden_gorevli_id int NOT NULL REFERENCES kullanici,
 kategori_id int NOT NULL REFERENCES kategori, bulunma_konum_id int NOT NULL REFERENCES konum,
 esya_adi varchar(100) NOT NULL, aciklama text NOT NULL, bulunma_tarihi date NOT NULL,
 kayit_zamani timestamp NOT NULL DEFAULT current_timestamp,
 durum varchar(20) NOT NULL DEFAULT 'Depoda' CHECK(durum IN ('Depoda','Eslesti','Teslim edildi'))
);
CREATE TABLE IF NOT EXISTS eslesme (
 eslesme_id serial PRIMARY KEY, bildirim_id int NOT NULL UNIQUE REFERENCES kayip_bildirimi,
 esya_id int NOT NULL UNIQUE REFERENCES bulunan_esya, dogrulayan_gorevli_id int NOT NULL REFERENCES kullanici,
 eslesme_zamani timestamp NOT NULL DEFAULT current_timestamp, dogrulama_notu text NOT NULL
);
CREATE TABLE IF NOT EXISTS teslim (
 teslim_id serial PRIMARY KEY, eslesme_id int NOT NULL UNIQUE REFERENCES eslesme,
 teslim_eden_gorevli_id int NOT NULL REFERENCES kullanici,
 teslim_zamani timestamp NOT NULL DEFAULT current_timestamp, teslim_notu text
);

CREATE OR REPLACE PROCEDURE eslesmeyi_dogrula(bid int, eid int, gid int, not_metni text)
LANGUAGE plpgsql AS $$
DECLARE b kayip_bildirimi%ROWTYPE; e bulunan_esya%ROWTYPE;
BEGIN
 IF NOT EXISTS (SELECT 1 FROM kullanici WHERE kullanici_id=gid AND rol='Gorevli') THEN
   RAISE EXCEPTION 'Görevli hesabı gerekli.';
 END IF;
 IF nullif(trim(not_metni),'') IS NULL THEN RAISE EXCEPTION 'Doğrulama notu girin.'; END IF;
 SELECT * INTO STRICT b FROM kayip_bildirimi WHERE bildirim_id=bid FOR UPDATE;
 SELECT * INTO STRICT e FROM bulunan_esya WHERE esya_id=eid FOR UPDATE;
 IF b.durum <> 'Acik' OR e.durum <> 'Depoda' OR b.kategori_id <> e.kategori_id
    OR e.bulunma_tarihi < b.kayip_tarihi THEN
   RAISE EXCEPTION 'Durum, kategori veya tarih eşleşmeye uygun değil.';
 END IF;
 INSERT INTO eslesme(bildirim_id,esya_id,dogrulayan_gorevli_id,dogrulama_notu)
 VALUES(bid,eid,gid,not_metni);
 UPDATE kayip_bildirimi SET durum='Eslesti' WHERE bildirim_id=bid;
 UPDATE bulunan_esya SET durum='Eslesti' WHERE esya_id=eid;
END $$;

CREATE OR REPLACE FUNCTION teslim_durumlarini_guncelle() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE m eslesme%ROWTYPE;
BEGIN
 IF NOT EXISTS (SELECT 1 FROM kullanici WHERE kullanici_id=NEW.teslim_eden_gorevli_id AND rol='Gorevli')
 THEN RAISE EXCEPTION 'Teslim için görevli hesabı gerekli.'; END IF;
 SELECT * INTO STRICT m FROM eslesme WHERE eslesme_id=NEW.eslesme_id;
 UPDATE kayip_bildirimi SET durum='Kapali' WHERE bildirim_id=m.bildirim_id;
 UPDATE bulunan_esya SET durum='Teslim edildi' WHERE esya_id=m.esya_id;
 RETURN NEW;
END $$;
CREATE OR REPLACE TRIGGER trg_teslim_durum
AFTER INSERT ON teslim FOR EACH ROW EXECUTE FUNCTION teslim_durumlarini_guncelle();


-- Teknik sürüm kaydı, kullanıcıların düzenlediği veya sildiği varsayılanları korur.
CREATE TABLE IF NOT EXISTS uygulama_gecisi (surum text PRIMARY KEY);
DO $$
BEGIN
    INSERT INTO uygulama_gecisi VALUES ('baslangic_listeleri_1') ON CONFLICT DO NOTHING;
    IF FOUND THEN
        INSERT INTO kategori(kategori_adi) VALUES
        ('Elektronik'),('Takı/Mücevher'),('Çanta ve Valiz'),('Kimlik ve Pasaport'),
        ('Cüzdan'),('Giyim'),('Gözlük'),('Anahtar'),('Kitap ve Belgeler'),('Oyuncak')
        ON CONFLICT (kategori_adi) DO NOTHING;
        INSERT INTO konum(terminal,konum_adi) VALUES
        ('İç Hatlar','Güvenlik Kontrolü'),('İç Hatlar','Giden Yolcu Salonu'),
        ('İç Hatlar','Bagaj Alım Alanı'),('İç Hatlar','Danışma'),('İç Hatlar','Biniş Kapıları'),
        ('Dış Hatlar','Pasaport Kontrolü'),('Dış Hatlar','Gelen Yolcu Salonu'),
        ('Dış Hatlar','Bagaj Alım Alanı'),('Dış Hatlar','Gümrüksüz Mağazalar'),('Dış Hatlar','Transfer Masası')
        ON CONFLICT (terminal,konum_adi) DO NOTHING;
    END IF;
END $$;

CREATE OR REPLACE PROCEDURE gorevli_kaydet(isim text, soyisim text, posta text, tel text, parola text, anahtar text)
LANGUAGE plpgsql AS $$
BEGIN
    IF anahtar IS NULL OR anahtar !~ '^[0-9]{11}$' OR
       encode(sha256(convert_to(anahtar,'UTF8')),'hex') <> '534a4a8eafcd8489af32356d5a7a25f88c70cfe0448539a7c42964c1b897a359' THEN
        RAISE EXCEPTION 'Görevli güvenlik anahtarı geçersiz.';
    END IF;
    INSERT INTO kullanici(ad,soyad,eposta,telefon,parola_hash,rol)
    VALUES(isim,soyisim,posta,tel,parola,'Gorevli');
END $$;

-- Önceki ders demosuna özgü temizlik. Kurulum bağlantısının işlemi içinde bir kez uygulanır.
DO $$
DECLARE
    demo record;
BEGIN
    IF current_database() <> 'havalimani_kayip_esya' THEN RETURN; END IF;
    INSERT INTO uygulama_gecisi VALUES ('kolye_ve_konum_duzenleme_1') ON CONFLICT DO NOTHING;
    IF NOT FOUND THEN RETURN; END IF;

    SELECT m.eslesme_id,b.bildirim_id,e.esya_id INTO demo
      FROM eslesme m
      JOIN kayip_bildirimi b USING(bildirim_id)
      JOIN bulunan_esya e USING(esya_id)
      JOIN teslim t USING(eslesme_id)
     WHERE m.eslesme_id=1 AND b.bildirim_id=1 AND e.esya_id=1
       AND lower(b.esya_adi)='kolye' AND lower(e.esya_adi)='kolye'
       AND b.kayip_tarihi=DATE '2026-11-30' AND e.bulunma_tarihi=DATE '2026-11-30'
       AND t.teslim_zamani::date=DATE '2026-11-30'
     FOR UPDATE OF m,b,e,t;
    IF FOUND THEN
        DELETE FROM teslim WHERE eslesme_id=demo.eslesme_id;
        DELETE FROM eslesme WHERE eslesme_id=demo.eslesme_id;
        DELETE FROM bulunan_esya WHERE esya_id=demo.esya_id;
        DELETE FROM kayip_bildirimi WHERE bildirim_id=demo.bildirim_id;
    END IF;

    CREATE TEMP TABLE atlas_varsayilan_konum(terminal text,konum_adi text) ON COMMIT DROP;
    INSERT INTO atlas_varsayilan_konum VALUES
        ('İç Hatlar','Güvenlik Kontrolü'),('İç Hatlar','Giden Yolcu Salonu'),
        ('İç Hatlar','Bagaj Alım Alanı'),('İç Hatlar','Danışma'),('İç Hatlar','Biniş Kapıları'),
        ('Dış Hatlar','Pasaport Kontrolü'),('Dış Hatlar','Gelen Yolcu Salonu'),
        ('Dış Hatlar','Bagaj Alım Alanı'),('Dış Hatlar','Gümrüksüz Mağazalar'),('Dış Hatlar','Transfer Masası');
    INSERT INTO konum(terminal,konum_adi)
        SELECT d.terminal,d.konum_adi FROM atlas_varsayilan_konum d
        WHERE NOT EXISTS(SELECT 1 FROM konum k WHERE (k.terminal,k.konum_adi)=(d.terminal,d.konum_adi))
        ON CONFLICT DO NOTHING;
    DELETE FROM konum k WHERE NOT EXISTS
        (SELECT 1 FROM atlas_varsayilan_konum d WHERE (k.terminal,k.konum_adi)=(d.terminal,d.konum_adi))
        AND NOT EXISTS(SELECT 1 FROM kayip_bildirimi b WHERE b.kayip_konum_id=k.konum_id)
        AND NOT EXISTS(SELECT 1 FROM bulunan_esya e WHERE e.bulunma_konum_id=k.konum_id);
END $$;

