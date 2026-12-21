# 8. İstasyon (Istasyon8)

Exit 8 / anomali tespit tarzı korku mini-oyunu. **Spigot / Paper 1.21.11**, **Java 21**.

Koridorda anomali **yoksa ileri**, **varsa geri** yürü. Üst üste 8 doğru karar = kaçış. Yanlış karar = İstasyon 0.

## Jar'ı GitHub'da derleme
1. Bu klasörü bir GitHub reposuna yükle (`main` dalına push).
2. **Actions** sekmesi → son `Build` çalışması → **Artifacts** → `Istasyon8-jar`.
3. Release istersen: `git tag v1.0.0 && git push origin v1.0.0` → jar otomatik Release'e eklenir.

Yerelde: `mvn clean package` → `target/Istasyon8-1.0.0.jar`

## Kurulum (oyun içi)
Jar'ı `plugins/` klasörüne at. Yetki: `istasyon.admin` (varsayılan OP), `istasyon.play` (herkes).

```
/istasyon setlobby
/istasyon create metro
/istasyon setspawn metro          # koridorun başında, ileri bakarak dur
/istasyon setforward metro [r]    # koridor çıkışında dur (tetikleyici merkezi)
/istasyon setbackward metro [r]   # spawn'ın ARKASINDA, giriş kapısında dur
/istasyon setsign metro           # İstasyon sayacı hologramı (TextDisplay)
/istasyon addanomaly metro <id>   # anomali noktası ekle (aşağıya bak)
/istasyon join metro   |  /istasyon leave
```
NPC: `/istasyon npc [arena]` durduğun yere NPC koyar, sağ tıklayan oyuna girer. `/istasyon npc remove` yakındaki NPC'yi siler.

Diğer: `list`, `delete`, `clearanomaly <arena> [id]`, `stats`, `top`, `reload`.

> Spawn ile "geri" tetikleyicisi arasında birkaç blok bırak; oyuncu doğduğunda yanlışlıkla tetiklememeli.
> Koridor tek bir fiziksel yer; her turda oyuncu spawn'a ışınlanır (döngü hissi).

## Anomaliler
`addanomaly <arena> <TİP>` veya varyantlı `<TİP>-isim` (örn. `BLOCK_CHANGE-kirmizi-hali`).
Aynı kimliğe birden fazla nokta eklersen hepsi birlikte aktif olur.

| Tip | Nasıl eklenir |
|---|---|
| `BLOCK_CHANGE` | Değişecek bloğa bak, elinde yerine geçecek blok olsun (boşsa kırmızı yün) |
| `LIGHT_FLICKER` | Yanıp sönecek lamba/Sea Lantern'e bak (nokta eklemesen de karanlık darbesi çalışır) |
| `STALKER_NPC` | Figürün duracağı yerde dur (oyuncuya bakar; yaklaşınca/arkanı dönünce kaybolur) |
| `SOUND_ANOMALY` | Nokta gerekmez (ayak sesi, kapı, fısıltı) |
| `EXTRA_OBJECT` | Nesnenin çıkacağı yüzeye bak, elinde blok tut (boşsa kafatası) |
| `TELEPORT_SIGN` | Bir tabelaya bak (yazılar `config.yml > sign-texts`) |
| `GRAVITY_DROP` | Tavandaki damlama noktasına bak |
| `PLAYER_MIRROR` | Kopyanın duracağı yerde dur, oyuncuya doğru bak |

`LIGHT_FLICKER` ve `SOUND_ANOMALY` hiç nokta eklenmese de çalışır; arena anında oynanabilir.

## Teknik notlar
- Her şey oyuncuya özel: `sendBlockChange`, `sendSignChange`, `spawnParticle`, `playSound` ve `setVisibleByDefault(false)` + `showEntity` ile sadece o oyuncuya görünen entity'ler. ProtocolLib gerekmez.
- Aynı arenadaki oyuncular `hidePlayer` ile birbirini görmez.
- Tüm görevler `BukkitRunnable`; anomali bitince/oyuncu çıkınca/plugin kapanınca iptal edilir, bloklar geri yüklenir, entity'ler silinir.
- Veri: `arenas.yml` (arenalar, anomaliler), `data.yml` (istatistikler).
- `config.yml > debug: true` ile adminlere çıkan anomali adı gösterilir.
