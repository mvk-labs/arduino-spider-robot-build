# 12-DOF Arduino Örümcek Robot — Tam Kurulum ve Teknik Rehber

> Bu rehber; orijinal dış web sayfası çevrimdışı olduğu için projenin kurulum, malzeme, kalibrasyon, kablolama, ters kinematik ve sorun giderme bilgilerinin tamamını **tek ve açık kaynak bir Türkçe dokümanda** toplar.

---

## 1. Gerekli Malzemeler ve El Aletleri

### Elektronik ve Güç
| Bileşen | Adet | Not |
| :--- |---:| :--- |
| Arduino Nano (`ATmega328P`) | 1 | Klon kartlarda IDE işlemci ayarı: `ATmega328P (Old Bootloader)` |
| Arduino Nano I/O Expansion Shield | 1 | **Kritik:** Servo `+5V` bakır yolu kazınarak izole edilmelidir |
| Mikro Servo (`SG90` veya **`EMAX ES08MD II`**) | 12 | 4 bacak × 3 eksen (`180°` standart servo) |
| `2×18650` Li-Ion Pil (3.7 V) + 2'li Pil Yatağı | 1 set | Seri bağlantıda ~7.4 V nominal (tam dolu 8.4 V) |
| Açma / Kapama Anahtarı (Switch) | 1 | Pil hattı üzerine seri |
| Voltaj Düşürücü (Buck Converter) | 1 | **SG90:** `LM2596S` (`5.0 V`, 3 A) · **ES08MD II:** **`XL4015` (5 A)** veya **2× 5 A UBEC** |
| `HC-05` veya `HC-06` Bluetooth Modülü | 1 | `9600 baud` SPP (Android `SpiderBot BT v2.0` uyumlu) |
| `SSD1306` I²C OLED Ekran (`0x3C`) | 1 | `A4 = SDA`, `A5 = SCL` *(canlı göz ifadeleri)* |
| *Opsiyonel:* `HC-SR04` Ultrasonik Sensör | 1 | Engel algılama modu için *(OLED ile aynı `A4`/`A5` pinlerini kullanır — aşağıya bakın)* |
| Dişi-Dişi Jumper Kablo | ~10 | OLED / BT / sensör bağlantıları |

### Mekanik, Bağlantı ve El Aletleri
- **3D Baskı Parçaları (22 adet):**
  - SG90 sürümü: [`cad/stl/`](../cad/stl/) ([`PARTS_LIST.md`](../cad/PARTS_LIST.md))
  - **`EMAX ES08MD II` sürümü (önerilen metal dişli yükseltme):** [`cad/stl_es08md2/`](../cad/stl_es08md2/) ([`README.md`](../cad/stl_es08md2/README.md))
- **`4× M3 × 30 mm` civata ve somun** (`body_d` ile `body_u` köşe gövde bağlantısı)
- Servo kutularından çıkan mikro montaj vidaları (`Ø1.6–2.0 mm` kendinden kılavuzlu)
- **Aletler:** Multimetre (süreklilik testi için zorunlu), maket bıçağı/ince uçlu kazıyıcı, havya, sıcak silikon tabancası, küçük yıldız tornavida.

---

## 2. 3D Baskı Parametreleri

| Ayar | Önerilen Değer |
| :--- | :--- |
| Katman yüksekliği | `0.20 mm` |
| Nozul | `0.4 mm` |
| Duvar sayısı | `3–4` duvar |
| Dolgu (Infill) | `%15–20` (esnemeyi azaltmak için `%20` gyroid önerilir) |
| Malzeme | PLA / PLA+ veya PETG |
| Tahmini toplam baskı süresi | **~7–8 saat** (tüm 22 parça) |

> **`ES08MD II` için ipucu:** Tüm parçaları basmadan önce [`es08md2_fit_gauge.stl`](../cad/stl_es08md2/es08md2_fit_gauge.stl) (~2 g) test kuponunu basarak motor gövdesi, `27.60 mm` vida ekseni ve `15T` horn uyumunu doğrulayın.

---

## 3. Kritik Güç Katmanı & Nano IO Shield `+5V` İzolasyonu

> [!WARNING]
> **Kapanma / Reset ve Aşırı Voltaj Uyarısı:**
> 1. **Servo beslemesi asla `7 V` yapılmamalıdır!** `SG90` ve `ES08MD II` servoların çalışma aralığı `4.8–6.0 V`'tur; voltaj düşürücü çıkışını **`5.0 V`** (multimetre ile ölçüp) ayarlayın. `7.4 V` pil doğrudan `VIN` pinine (Arduino Nano regülatörü) veya ayrı bir hatla bağlanabilir; servo hattına bağlamayın.
> 2. **Shield `+5V` bakır yolu izolasyonu:** Birçok Arduino Nano I/O Expansion Shield kartında 12 servonun bağlı olduğu `+5V` rayı, doğrudan Nano'nun lojik `+5V` hattına bağlıdır. Multimetre süreklilik (bıp) modunda iki `+5V` arasında kısa devre varsa o bakır yolu dikkatlice **kazıyarak/keserek ayırın**.
> 3. **`GND` hatları mutlaka ORTAK kalmalıdır.** (Pil `−`, Buck `OUT−`, Nano `GND`, tüm servolar, OLED ve `HC-05`/`06` ortak toprakta birleşir.)
> 4. **Akım kapasitesi:** `LM2596S` (`~2–3 A` sürekli) `SG90` ile ucu ucuna çalışır; **12× `ES08MD II`** gibi metal dişli dijital servolarda **`XL4015` (5 A)** veya **2× 5 A UBEC** (ön 2 bacak + arka 2 bacak ayrı `5.0 V`, ortak `GND`) kullanın.

---

## 4. Servo Pin Haritası ve Modül Bağlantıları

### 12 Servo Pin Dizisi (`servo_pin[4][3]`)
```cpp
const int servo_pin[4][3] = {
  {3,  4,  2},   // Bacak 0: {coxa, femur, tibia}
  {6,  7,  5},   // Bacak 1
  {9,  8,  10},  // Bacak 2
  {12, 11, 13}   // Bacak 3
};
```

### Çevre Birimleri
| Modül | Pin Bağlantısı | Not |
| :--- | :--- | :--- |
| **`SSD1306` OLED (`0x3C`)** | `SDA → A4` · `SCL → A5` · `VCC → 5V (Lojik)` · `GND → Ortak` | `03_bluetooth_oled_control.ino` |
| **`HC-05` / `HC-06` Bluetooth** | `TXD → D0 (RX)` · `RXD → D1 (TX)` · `VCC → 5V (Lojik)` · `GND → Ortak` | `9600 baud` · *Kod yüklerken `RX`/`TX` pinlerini sökün!* |
| *Opsiyonel:* **`HC-SR04` Ultrasonik** | `TRIG → D19 (A5)` · `ECHO → D18 (A4)` · `VCC → 5V` · `GND → Ortak` | `NewPing` kütüphanesi, `MAX_DISTANCE = 200 cm`. **Dikkat:** `A4`/`A5` pinlerini kullandığı için OLED ile aynı anda kullanacaksanız farklı dijital pinlere taşıyın. |

*İyi uygulama:* `HC-05`/`HC-06` `RXD` pini genelde `3.3 V` lojik seviyelidir; Arduino `D1 (TX)` çıkışından gelirken `1 kΩ + 2 kΩ` gerilim bölücü kullanmak modül ömrünü uzatır.

---

## 5. Adım Adım Montaj ve `90°` Kalibrasyon

1. **Bacak simetrisi:** Robotun **1. ve 4. bacakları** birbirinin aynı tipidir; **2. ve 3. bacakları** da birbirinin aynı (aynalı) tipidir (`coxa_l`/`tibia_l` vs `coxa_r`/`tibia_r`).
2. **Montaj öncesi `90°` merkezleme (zorunlu!):**
   - Arduino IDE'de **Board:** `Arduino Nano`, **Processor:** `ATmega328P (Old Bootloader)` *(eski/klon kartlarda)* seçin.
   - [`01_servo_center_90.ino`](../arduino/01_servo_center_90/01_servo_center_90.ino) kodunu yükleyip 12 servoyu da `5.0 V` ile enerjilendirin.
   - Bütün servolar `90°` merkez konumuna gelip sabitlendiğinde **konumlarını bozmadan** servo hornlarını dik/düz açıda takın.
3. **Mekanik birleştirme:**
   - 4× `coxa` servosunu `body_u` köşe yuvalarına vidalayın ve `body_d` ile **`4× M3 × 30 mm` civata + somun** kullanarak gövdeyi kapatın.
   - `coxa_l`/`r` → `femur_1` → `tibia_l`/`r` sırasıyla eklemleri kurun; karşı taraftaki pasif yataklara `8× s_hold` pimlerini vidalayın.
   - `2×18650` pil yatağı, anahtar ve buck modülünü gövdeye sabitleyin (kabloların bacak hareketine dolanmaması için üstte toplayın).

---

## 6. Arduino Kütüphaneleri ve Test Akışı

**Arduino IDE → Sketch → Include Library → Manage Libraries** menüsünden kurun *(harici `.zip` gerekmez)*:
- `Servo` *(Arduino ile yerleşik)*
- `FlexiTimer2` *(`20 ms` kesme tabanlı servo zamanlayıcısı)*
- `Adafruit SSD1306` ve `Adafruit GFX Library` *(yalnızca `03_bluetooth_oled_control` için)*
- *Opsiyonel:* `NewPing` *(yalnızca `HC-SR04` engel algılama yazacaksanız)*

### Örnek 1 — Tekrarlı Hareket Demosu ([`02_repetitive_movements.ino`](../arduino/02_repetitive_movements/02_repetitive_movements.ino))
`Serial Monitor: 115200 baud`. Robot sürekli şu 10 adımlık döngüyü yürütür:
1. Ayağa kalk (2 sn bekle)
2. 5 adım ileri (2 sn bekle)
3. 5 adım geri (2 sn bekle)
4. Sağa dön (2 sn bekle)
5. Sola dön (2 sn bekle)
6. El salla (2 sn bekle)
7. El sıkış (2 sn bekle)
8. Gövde dansı
9. Otur (2 sn bekle)
10. Başa dön

### Örnek 2 — Bluetooth + OLED Kontrol ([`03_bluetooth_oled_control.ino`](../arduino/03_bluetooth_oled_control/03_bluetooth_oled_control.ino))
- Yükleme sırasında `HC-05`/`HC-06`'nın `RX`/`TX` kablolarını ayırın; yükleme bitince geri takın (`9600 baud`).
- Android telefon ayarlarından modülü eşleştirin (genelde **PIN:** `1234` veya `0000`).
- **Releases** sayfasındaki `SpiderBot-BT-v2.0.apk` (`80.8 KB`) uygulamasını kurup bağlanın.
- Komut tablosu: `F` (İleri, `happy`), `B` (Geri, `triste`), `L` (Sola, `enfado1`), `R` (Sağa, `enfado`), `U` (El sıkış), `W` (El salla), `V` (Dans). *(Not: `case 'V':` bloğunda `break;` eksik olduğu için dans bitince seri porta `"Error"` düşer; hareket etkilenmez.)*

---

## 7. Ters Kinematik (IK) Mekanik Sabitleri

Kodlarda kullanılan gerçek gövde/bacak geometrisi (`mm`):

| Sabit | Değer | Anlamı |
| :--- |---:| :--- |
| `length_a` | `55.0 mm` | Femur eksen uzunluğu |
| `length_b` | `77.5 mm` | Tibia eksen uzunluğu |
| `length_c` | `27.5 mm` | Coxa ofset uzunluğu |
| `length_side` | `71.0 mm` | Gövde köşe servo aralığı |
| `z_absolute` / `z_boot` | `-28.0 mm` | Başlangıç / oturma yüksekliği |
| `z_default` | `-50.0 mm` | Normal ayakta duruş yüksekliği |
| `z_up` | `-30.0 mm` | Adım atarken bacak kaldırma yüksekliği |
| `x_default` / `y_default` | `62.0 mm` | Varsayılan ayak konumu |
| `y_step` | `40.0 mm` | Tek adım uzunluğu |

---

## 8. Sık Karşılaşılan Sorunlar (Troubleshooting)

| Belirti | Sebep | Çözüm |
| :--- | :--- | :--- |
| Robot adım atarken kapanıp yeniden başlıyor | IO Shield `+5V` hattı ortak veya buck akımı yetersiz | Shield bakır yolunu kazıyıp ayırın (`GND` ortak); `ES08MD II` için `5 A` buck/UBEC kullanın |
| Arduino IDE `avrdude: stk500_recv()` hatası | Yanlış bootloader veya takılı BT modülü | Processor'ü **`ATmega328P (Old Bootloader)`** yapın ve `D0`/`D1` Bluetooth kablolarını sökün |
| Bacaklar ters açıyla çarpışıyor | `90°` merkezleme yapılmadan horn takıldı | Hornları çıkarın, `01_servo_center_90.ino` ile enerjilendirin ve tekrar düz takın |
| Servo horn `ES08MD II` miline oturmuyor | SG90/MG90S `21T` horn denendi | `ES08MD II` **`15T`** spline kullanır; kendi kutusundan çıkan hornları takın |
| Telefon bağlanıyor ama robot hareket etmiyor | `TX`/`RX` düz bağlanmış veya baud yanlış | `HC-05 TXD → Nano D0 (RX)`, `RXD → D1 (TX)` çapraz bağlayın; `9600 baud` doğrulayın |
