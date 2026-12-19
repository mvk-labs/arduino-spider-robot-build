# EMAX ES08MD II Versiyonu — 3D Baskı Parçaları (`cad/stl_es08md2/`)

Bu klasör, Regis Hsu'nun **GNU GPL** lisanslı SG90 örümcek robot tasarımının (`../stl/`) **EMAX ES08MD II** (**dijital, metal dişli, `15T` spline, `23.0 × 11.5 × 24.0 mm`, `27.60 mm` vida ekseni**) servolarına göre hassas revize edilmiş **tamamen watertight (9/9 kapalı manifold)** sürümüdür.

> Orijinal SG90 STL seti (`../stl/`) **değiştirilmeden** korunmuştur.

![EMAX ES08MD II STL Revizyonu ve Kesit Doğrulaması](../../docs/images/es08md2_upgrade_overview.png)

## Neden Revizyon Gerekti?

| Parametre | Orijinal SG90 STL | `EMAX ES08MD II` | Yapılan Değişiklik |
| :--- | :--- | :--- | :--- |
| **Gövde ölçüsü (U × G × Y)** | `22.2–23.0 × 12.2 × 29` | **`23.0 × 11.5 × 24.0 mm`** | Daha ince (`-0.7 mm`) ve daha kompakt |
| **Servo cep genişliği** | `13.00 mm` | **`12.00 mm`** | `+0.50 mm/yan` iç yanak → `0.25 mm/yan` net FDM boşluğu (sallanma yok) |
| **Servo cep uzunluğu** | `23.50 mm` | **`23.50 mm`** | Korundu (`23.0 mm` gövdeye `0.25 mm/yan` boşluk) |
| **Vida delik ekseni (pitch)** | `28.00 mm` | **`27.60 mm`** | Eski delikler doldurulup `27.60 mm` ekseninde yeniden delindi |
| **Pilot delik çapı** | `Ø2.00` / `Ø1.60 mm` | **`Ø1.80 mm`** *(gövde `Ø1.60`)* | Tüm `coxa`/`tibia` parçalarında eşitlendi (kendinden kılavuzlu M2/EMAX vida) |
| **Horn yuvası (`15T`)** | `7.50 → 4.20 mm` konik | **`~5.8 → 4.0 mm` (`15T`)** | Orijinal konik yuva zaten uyumlu olduğundan korundu + test kuponu eklendi |
| **Sol/sağ `tibia` simetrisi** | `99.69` vs `100.25 mm` | **`99.69 mm` (tam ayna)** | `tibia_r.stl`, onarılan `tibia_l.stl`'nin tam X-aynası yapıldı |

## Dosya Listesi (22 Baskı + 1 Opsiyonel Test Kuponu)

| Dosya | Adet | Ölçü (mm) | Durum / Değişiklik |
| :--- |---:| :--- | :--- |
| `body_d.stl` | 1 | `107.50 × 83.00 × 15.00` | Değişmedi (taban gövde, watertight) |
| `body_u.stl` | 1 | `107.50 × 84.00 × 9.61` | 4 köşe yuva `12.0 mm` (iç duvar `+0.50 mm` + ön tırnak), `8× Ø1.60 @ 27.60 mm` |
| `coxa_l.stl` | 2 | `16.27 × 43.50 × 35.10` | Cep `12.00 × 23.50 mm`, `2× Ø1.80 @ 27.60 mm`, SketchUp açıklığı onarıldı |
| `coxa_r.stl` | 2 | `16.27 × 43.50 × 35.10` | Cep `12.00 × 23.50 mm`, `2× Ø1.80 @ 27.60 mm`, SketchUp açıklığı onarıldı |
| `femur_1.stl` | 4 | `37.50 × 67.00 × 12.00` | Konik horn yuvası korundu; `20` iç çapak üçgeni ve açıklıklar onarıldı |
| `tibia_l.stl` | 2 | `16.26 × 20.00 × 99.69` | Cep `12.00 × 23.50 mm`, `2× Ø1.80 @ 27.60 mm`, watertight |
| `tibia_r.stl` | 2 | `16.26 × 20.00 × 99.69` | `tibia_l`'nin tam X-aynası, `Ø1.80 @ 27.60 mm`, watertight |
| `s_hold.stl` | 8 | `6.00 × 15.99 × 12.00` | Değişmedi (pasif rulman pimi) |
| **`es08md2_fit_gauge.stl`** | *1* | `56.00 × 22.00 × 4.50` | **Önce bunu basın (~2 g):** `12.0 × 23.5 mm` cep, `27.6 mm` delik ve `5.8 / 6.2 / 6.6 mm` horn test yuvaları |

## Baskı Ayarları ve Güç Uyarısı

- **Önerilen FDM Ayarı:** `0.20 mm` katman · `0.4 mm` nozul · `3–4` duvar · `%20–25` gyroid dolgu · **PETG veya PLA+**. *(İlk önce `es08md2_fit_gauge.stl` parçasını basıp elinizdeki gerçek ES08MD II motor ve 15T plastik horn ile deneyin; çok sıkıysa slicer'da `Horizontal Expansion: -0.05 mm` verin.)*
- **Horn Notu:** **EMAX ES08MD II**, `15T` (~`4.0 mm`) spline kullanır; SG90/MG90S hornları (`21T`) **uymaz**. Kutusundan çıkan EMAX `15T` tek kollu hornları kullanın.
- **Güç Beslemesi Uyarısı:** 12× `ES08MD II` servo zorlanmada adet başı **`~0.9–1.1 A`** pik akım çekebilir (`1.6 kgf·cm @ 4.8V` / `2.0 kgf·cm @ 6.0V`, `0.10 s/60°`). Mevcut `LM2596S` (`~2–3 A`) yüksek yükte yetmeyebilir:
  - **`XL4015` (5 A)** veya daha iyisi **2× 5 A UBEC** (ön 2 bacak + arka 2 bacak ayrı `5.0 V`, **ortak `GND`**) kullanın.
  - **Nano IO Expansion Shield `+5V` bakır yolu izolasyonu** (`GND` ortak) bu sürümde de zorunludur!

## Atıf ve Lisans

- Taban 3D mekanik tasarım **Regis Hsu**'nun **GNU GPL** lisanslı [Thingiverse #1009659](https://www.thingiverse.com/thing:1009659) / [regishsu/SpiderRobot](https://github.com/regishsu/SpiderRobot) çalışmasına dayanmaktadır.
- `ES08MD II` uyarlamaları ve manifold onarımları `trimesh` + `manifold3d` ile yapılmış ve kesit ölçümleriyle doğrulanmıştır (**GNU GPL** kapsamında paylaşılır).
