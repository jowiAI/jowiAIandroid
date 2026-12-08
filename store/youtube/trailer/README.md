# Workis 90 saniyede — kanal fragmanı

Kodla çizilen 90 saniyelik film (1920×1080, 30 fps), Türkçe ve İngilizce. Hazır görüntü, kayıt ya da müzik yok.

- `film.js` — bütün sahneler: `Film.render(ctx, t, lang)`. Yazılar `S.tr` / `S.en` tablolarında.
- `index.html` — tarayıcıda oynatıcı (dil seçimi, ileri-geri sarma).
- `render.mjs` — başsız Chrome ile kareleri JPEG olarak yazar (Node 22, bağımlılık yok).
- `encode.swift` — kareleri H.264 MP4'e kodlar (AVAssetWriter; ffmpeg gerekmez).
- `score.py` — müzik ve ses efektleri; numpy ile sentezlenir, zamanlar sahnelerle eşlidir.
- `mux.swift` — sessiz filmi sesle birleştirir, görüntüyü yeniden kodlamaz.

## Yeniden üretmek

```sh
T=$(mktemp -d)
python3 score.py $T/score.wav
afconvert -f m4af -d aac -b 192000 $T/score.wav $T/score.m4a
mkdir -p out
for l in tr en; do
  node render.mjs $T/frames_$l $l 30
  swift encode.swift $T/frames_$l $T/v_$l.mp4 30
  swift mux.swift $T/v_$l.mp4 $T/score.m4a out/workis-90sn-$l.mp4
done
```

`out/` depoya girmez (iki dosya yaklaşık 24 MB, yukarıdaki komutlarla yeniden üretilir).

## Yayın

youtube.com/@workisai — Türkçe `youtu.be/seywnKET93M` (kanal fragmanı), English `youtu.be/XeV2a2ilCbU`.
Firma adları ve tutarlar örnektir; Jowi'nin filmdeki cümleleri film için yazıldı.
