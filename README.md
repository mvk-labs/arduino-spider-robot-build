# Arduino SG90 4-Bacaklı Örümcek Robot (Quadruped) — Kurulum ve Kod Derlemesi

12 serbestlik dereceli (12-DOF, bacak başı 3× SG90/MG90S servo) **Arduino Nano** tabanlı 4 bacaklı örümcek robot projesi için temizlenmiş kaynak kod, STL parça seti, özgün **`SpiderBot BT v2.0`** Android kumanda uygulaması ve Türkçe kurulum rehberi.

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/images/spider_real_photo.jpg" alt="Gerçek Prototip Fotoğrafı" width="100%"/><br/>
      <b>Gerçek Prototip (Arduino Nano + 12× SG90)</b>
    </td>
    <td align="center" width="50%">
      <img src="docs/images/spider_walking_demo.gif" alt="Yürüme Demosu GIF" width="100%"/><br/>
      <b>Yürüme Demosu</b> — Tam 41 sn HD video (<code>spider_walking_demo.mp4</code>, 4.85 MB) <b>Releases</b> bölümünde
    </td>
  </tr>
</table>

![SG90 Örümcek Robot 3D Baskı Parçaları](docs/images/stl_parts_overview.png)

> **Kaynak ve Atıf (Attribution):**  
> - **3D Mekanik Tasarım (`cad/stl/*.stl`):** **Regis Hsu** — [Thingiverse #1009659 (Spider robot - SG90)](https://www.thingiverse.com/thing:1009659) / [GitHub: regishsu/SpiderRobot](https://github.com/regishsu/SpiderRobot) — **GNU GPL**.  
> - **Arduino Kodları:** **Robot LK** başlıklarını koruyan `.ino` kaynak kodları bu depoda derlenmiştir *(orijinal dış web sayfası çevrimdışı olduğundan kurulum, malzeme, `HC-SR04`/OLED/BT bağlantıları, ters kinematik sabitleri ve sorun giderme rehberinin tamamı doğrudan [docs/KURULUM_REHBERI.md](docs/KURULUM_REHBERI.md) altında Türkçe ve açık kaynak olarak hazırlanmıştır).*  
> - **Android Bluetooth Kumanda Uygulaması (`SpiderBot BT v2.0`, `android_app/`):** Bu depo için sıfırdan tasarlanıp yazılmıştır (saf Android SDK / Java, `80.8 KB`, 3 renk teması, animasyonlu mini örümcek, canlı OLED gözler, otomatik rotalar, Android 7–15 uyumlu).  
> - **`EMAX ES08MD II` STL Yükseltmesi (`cad/stl_es08md2/`):** Kesit ölçümleriyle bu depo kapsamında uyarlanıp watertight olarak doğrulanmıştır.

---

## 📱 Yeni Tasarlanan Android Uygulaması — `SpiderBot BT v2.0`

Robot LK'nın eski APK'sı yerine **sıfırdan tasarlanmış, yalnızca `80.8 KB` boyutunda, reklamsız, renkli ve animasyonlu** Android Bluetooth (HC-05 / HC-06 SPP) kumanda uygulaması:

![SpiderBot BT v2.0 Android Uygulama Önizlemesi](docs/images/android_app_preview.png)

- **3 Canlı Neon Tema:** Tek dokunuşla **Cyan Neon**, **Emerald Matrix** ve **Sunset Amber** palet geçişi (OLED gözler, D-Pad gradyanları ve mini robot rengi anlık değişir).
- **Animasyonlu Mini Örümcek Göstergesi (`SpiderMiniView`):** D-Pad merkezinde 4 bacaklı robotun yürüyüş, dönüş, el sıkışma, el sallama ve dans hareketlerini üstten canlı canlandırır.
- **Canlı SSD1306 OLED Önizleme (`OledEyeView`):** Robotun gerçek `0x3C` ekranındaki `happy()`, `triste()`, `enfado()`, `enfado1()`, `abre()`, `cierra()` ifadelerini bakış kaydırma efekti ve **5 manuel ifade test çipiyle** birebir yansıtır.
- **Basılı Tut = Sürekli Yürü (`Hold Mode`):** `Tek Adım` / `Basılı Tut` geçişi; parmağı basılı tutunca güvenli `1.2 s` aralıkla komut tekrarlar, bırakınca durur.
- **Otomatik Rotalar & Şov:** **`Devriye`** (`F→R→F→L`), **`Selamla`** (`W→U→V`) ve **`Kare Tur`** makroları + **`■ Dur`** butonu.
- **Modern Bluetooth & Seri Konsol:** Android 12+ `BLUETOOTH_CONNECT`/`SCAN` (konum istemez), kapatılabilir sci-fi tuş sesi, titreşim, canlı `TX` sayacı/süre ve **özel seri komut gönderme kutusu**.
- **APK Derleme:** `python android_app/build_apk.py` *(JDK 17 + Android SDK Build-Tools 35; Gradle gerektirmez).* Hazır imzalı APK (`SpiderBot-BT-v2.0.apk`) **Releases** sayfasında paylaşılır.

---

## Donanım ve Malzeme Listesi

![12-DOF Örümcek Robot Parçalar ve Donanım Kataloğu](docs/images/bom_components.png)

| Bileşen | Adet | Açıklama |
|---|---:|---|
| Arduino Nano | 1 | Ana mikrodenetleyici |
| Nano I/O Expansion Shield | 1 | 12 servo ve modül bağlantı kartı |
| SG90 / MG90S Mikro Servo | 12 | 4 bacak × 3 eksen (12-DOF) |
| HC-05 / HC-06 Bluetooth Modülü | 1 | Seri port (`9600 baud`) üzerinden telefon kontrolü |
| SSD1306 I²C OLED Ekran | 1 | `0x3C` adresli göz/ifade animasyonları *(yalnızca `03_bluetooth_oled_control`)* |
| 2×18650 Li-Ion Pil + LM2596S Buck | 1 set | Harici 5 V servo beslemesi |
| 3D Baskı Parçaları | 22 adet | SG90: 8 tekil STL ([cad/PARTS_LIST.md](cad/PARTS_LIST.md)) · **ES08MD II (Yükseltme):** 8+1 STL ([cad/stl_es08md2/](cad/stl_es08md2/README.md)) |

> [!WARNING]
> **Kritik Donanım Notu — Nano IO Expansion Shield 5V Güç Yolu İzolasyonu:**  
> Bazı **Arduino Nano IO Expansion Shield** kartlarında 12 servonun bağlı olduğu `+5V` güç hattı, kart üzerindeki bakır yolla doğrudan Arduino Nano'nun `+5V` lojik hattına bağlıdır. 12 adet SG90/MG90S servo aynı anda akım çektiğinde gerilim çökmesi oluşur ve **Arduino sürekli kapanıp sıfırlanır (brown-out / reset)**.
> - **Çözüm:** Multimetre (süreklilik/bıp testi) ile shield üzerindeki servo `5V` hattını lojik `5V` hattından ayıran bakır yolu tespit edip **dikkatlice kazıyarak/keserek ayırın** (`GND` hatları **ortak** kalmalıdır).
> - Ardından **12 servonun `V+` hattını yalnızca harici `LM2596S` (5.0 V) çıkışından**, Arduino Nano'yu ise ayrı hattan/USB'den (ortak `GND` ile) besleyin.
> - *Montaj sonrası enerji vermeden önce iki `5V` hattı arasında kısa devre olmadığını multimetre ile tekrar doğrulayın.*

---

## ⚙️ Yükseltme Sürümü — `EMAX ES08MD II` (Metal Dişli · Dijital · 15T)

SG90'dan daha sağlam, hızlı ve hassas dijital metal dişli **`EMAX ES08MD II`** (`23.0 × 11.5 × 24.0 mm`, `12 g`, `1.6/2.0 kgf·cm`, `0.10 s/60° @ 6.0V`, `15T` spline) için orijinal STL'lerin kesit ölçümleriyle revize edilmiş **tamamen watertight (9/9 kapalı manifold)** sürümü eklendi:

![EMAX ES08MD II STL Revizyonu ve Kesit Doğrulaması](docs/images/es08md2_upgrade_overview.png)

- **Neler değişti?** Tüm servo yuvaları `13.00 → 12.00 mm` (`±0.50 mm` yanak, `0.25 mm/yan` FDM boşluğu), vida ekseni `28.00 → 27.60 mm` (`Ø1.80` / gövde `Ø1.60`), `tibia_l`/`tibia_r` tam simetrik (`99.69 mm`) ve SketchUp açıklıkları onarıldı. Orijinal `cad/stl/` (SG90) korundu.
- **Önce Test Kuponu:** [`es08md2_fit_gauge.stl`](cad/stl_es08md2/es08md2_fit_gauge.stl) (~2 g) ile elinizdeki gerçek ES08MD II gövde ve `15T` horn uyumunu 10 dakikada doğrulayabilirsiniz.
- **Detaylı Tablo & Güç Notu:** [`cad/stl_es08md2/README.md`](cad/stl_es08md2/README.md) *(12× ES08MD II zorlanmada pik akımı yüksek olduğundan `LM2596S` yerine **`XL4015` 5 A** veya **2× 5 A UBEC** önerilir).*

---

## Servo Pin Haritası

Tüm `.ino` dosyalarında tanımlı ortak `servo_pin[4][3]` dizisi:

```cpp
const int servo_pin[4][3] = {
  {3, 4, 2},    // Bacak 0
  {6, 7, 5},    // Bacak 1
  {9, 8, 10},   // Bacak 2
  {12, 11, 13}  // Bacak 3
};
```

- **I²C OLED (`SSD1306`):** Adres `0x3C` (`Wire.h` — Arduino Nano `A4 = SDA`, `A5 = SCL`).

---

## Klasör Yapısı

```text
arduino-spider-robot-build/
├── README.md
├── .gitignore
├── android_app/
│   ├── AndroidManifest.xml                 # Android 7–15 (API 24–35) izin & uygulama tanımı
│   ├── build_apk.py                        # Gradle'sız tek komut APK derleme & imzalama betiği
│   ├── res/                                # İkonlar (mdpi–xxxhdpi) ve tema kaynakları
│   └── src/com/mvklabs/spiderbot/
│       ├── MainActivity.java               # 3 tema, BT SPP, Hold, Rota, Ses, TX/RX konsol
│       ├── OledEyeView.java                # Canlı SSD1306 (0x3C) göz ifade & bakış bileşeni
│       └── SpiderMiniView.java             # Animasyonlu 4-bacak mini yürüyüş göstergesi
├── arduino/
│   ├── 01_servo_center_90/
│   │   └── 01_servo_center_90.ino          # Montaj öncesi 12 servoyu 90° merkezler
│   ├── 02_repetitive_movements/
│   │   └── 02_repetitive_movements.ino     # Tekrarlı yürüyüş/dans demosu (115200 baud debug)
│   └── 03_bluetooth_oled_control/
│       └── 03_bluetooth_oled_control.ino   # Bluetooth (9600 baud) + OLED göz ifadeleri
├── cad/
│   ├── PARTS_LIST.md                       # Ölçülmüş boyut, üçgen ve adet tablosu (SG90)
│   ├── stl/                                # 8 tekil STL — Orijinal SG90 (toplam 22 adet baskı)
│   └── stl_es08md2/                        # 8+1 watertight STL — EMAX ES08MD II + test kuponu
│       └── README.md                       # Ölçü karşılaştırması, baskı ve 5A güç notları
└── docs/
    ├── KURULUM_REHBERI.md                  # Tam Türkçe kurulum, IK, HC-SR04/BT/OLED & sorun giderme
    └── images/
        ├── spider_real_photo.jpg           # Gerçek prototip fotoğrafı
        ├── spider_walking_demo.gif         # Kısa yürüme demosu animasyonu (README)
        ├── bom_components.png              # Parça ve donanım kataloğu görseli
        ├── assembly_guide.png              # 6 adımlı yapım rehberi & pin şeması
        ├── es08md2_upgrade_overview.png    # ES08MD II STL revizyonu & kesit doğrulaması
        ├── android_app_preview.png         # SpiderBot BT v2.0 arayüz önizlemesi
        └── stl_parts_overview.png          # STL geometrisinden üretilen 2×4 parça önizlemesi
```

---

## Kurulum ve Çalıştırma (Arduino IDE)

![Adım Adım Yapım Rehberi ve Pin Bağlantı Şeması](docs/images/assembly_guide.png)

> Detaylı malzeme/el aleti listesi (`4× M3×30 mm` civata/somun), `ATmega328P (Old Bootloader)` uyarısı, `HC-SR04` (`A4`/`A5`) pinleri, ters kinematik sabitleri ve sorun giderme tablosu için: **[docs/KURULUM_REHBERI.md](docs/KURULUM_REHBERI.md)**

1. **Gerekli Kütüphaneler** *(Arduino IDE → Sketch → Include Library → Manage Libraries)*:
   - `Servo` *(Arduino ile yerleşik)*
   - `FlexiTimer2` *(bacak servis zamanlayıcısı — `20 ms`)*
   - `Adafruit SSD1306` ve `Adafruit GFX Library` *(yalnızca `03_bluetooth_oled_control` için)*
2. **Montaj Öncesi Kalibrasyon:** Önce [`01_servo_center_90.ino`](arduino/01_servo_center_90/01_servo_center_90.ino) kodunu yükleyip 12 servoyu `90°` konumuna getirerek mekanik kolları takın.
3. **Hareket Testi:** [`02_repetitive_movements.ino`](arduino/02_repetitive_movements/02_repetitive_movements.ino) dosyasını yükleyin (`Serial Monitor: 115200 baud`).
4. **Bluetooth + OLED Kontrol:** [`03_bluetooth_oled_control.ino`](arduino/03_bluetooth_oled_control/03_bluetooth_oled_control.ino) dosyasını yükleyin (`9600 baud`). *Not: Kod yüklerken HC-05/HC-06 modülünün RX/TX bağlantısını çıkarın.*

### Bluetooth Seri Komutları (`03_bluetooth_oled_control.ino`, `9600 baud`)

| Karakter | İşlev | OLED İfade |
|---|---|---|
| `F` | İleri adım (`step_forward`) | `happy()` |
| `B` | Geri adım (`step_back`) | `triste()` |
| `L` | Sola dönüş (`turn_left`) | `enfado1()` |
| `R` | Sağa dönüş (`turn_right`) | `enfado()` |
| `U` | El sıkışma (`hand_shake`) | — |
| `W` | El sallama (`hand_wave`) | — |
| `V` | Gövde dansı (`body_dance`) | — |

> **Bilinen Küçük Kod Notu:** Orijinal Robot LK `03_bluetooth_oled_control.ino` dosyasının `case 'V':` bloğunda `break;` eksik olduğu için dans sonrası seri porta `"Error"` yazdırılır; hareket çalışmaya devam eder. *(Orijinal akış korunmuştur.)*

---

## Lisans Notu

- `cad/stl/` altındaki 3D modeller **Regis Hsu**'nun **GNU GPL** lisanslı [Thingiverse #1009659](https://www.thingiverse.com/thing:1009659) çalışmasına aittir.
- `arduino/` altındaki `.ino` dosyaları **Robot LK** kaynak başlıklarını (`//Robot Lk`) koruyacak şekilde düzenlenmiş klasör yapısıyla sunulmuştur; telif ve lisans koşulları ilgili özgün sahiplerine aittir.
- `android_app/` altındaki **SpiderBot BT v2.0** uygulaması bu depo kapsamında özgün olarak geliştirilmiştir.
