# Emerald Launcher

Launcher Minecraft: Java Edition na Androida. Przy pierwszym uruchomieniu sam instaluje Minecrafta 1.21.11 z Fabric i zestawem modów ustawionych pod telefon. Można grać na koncie Microsoft z kupionym Minecraftem albo na koncie offline (sam nick).

## Pobieranie

Instalator (plik APK) jest w zakładce [Releases](https://github.com/Poter000/AMJ-Emerald/releases/latest).

Plik z `arm64-v8a` w nazwie pasuje do prawie każdego telefonu z ostatnich lat.

Instalacja:

1. Pobierz APK na telefonie.
2. Otwórz go. Android zapyta o zgodę na instalowanie aplikacji z tego źródła (przeglądarki albo menedżera plików). Zezwól.
3. Uruchom Emerald, dodaj konto i naciśnij przycisk gry. Konto Microsoft: Dodaj konto → Microsoft, potem wpisz pokazany kod na microsoft.com/link. Konto offline: wystarczy nick.

Pierwsze uruchomienie pobiera grę i mody, około 520 MB, więc lepiej zrobić to na Wi-Fi. Później gra startuje bez pobierania.

Wymagania: Android 8.0 lub nowszy, OpenGL ES 3.0 (zalecane 3.2), najlepiej 4 GB RAM lub więcej. Na telefonach z OpenGL ES 3.2 launcher domyślnie używa renderera MobileGlues, na starszych Krypton Wrapper. Renderer można zmienić w ustawieniach. Jeśli telefon nie ma OpenGL ES 3.0, launcher powie o tym przed startem zamiast pokazywać czarny ekran.

## Aktualizacje

Od wersji 0.2.0 launcher sam sprawdza przy starcie, czy w Releases jest nowsza wersja. Na Wi-Fi pobiera ją od razu w tle, a na danych komórkowych najpierw pyta. Gdy plik jest gotowy, pokazuje okno z przyciskiem „Zainstaluj”. Android za pierwszym razem poprosi o zgodę na instalowanie aplikacji z Emerald. Bez roota Android nie pozwala aplikacji zainstalować się bez potwierdzenia, więc to jedno stuknięcie zostaje. Gra, światy i ustawienia zostają.

Wersję 0.1.0 trzeba raz zaktualizować ręcznie: pobierz nowy APK i zainstaluj go na starą wersję.

## Co instaluje

Minecraft 1.21.11, Fabric Loader 0.20.1 i mody:

- wydajność: Sodium, Lithium, FerriteCore, EntityCulling, MoreCulling, Dynamic FPS
- mapa: Xaero's Minimap, Xaero's World Map
- wygoda: JEI, Zoomify, Mouse Tweaks, Shulker Box Tooltip, Mod Menu
- wygląd: Capes, WaveyCapes, Punchy, Song Island
- PvP i HUD: uku's Armor HUD, Totem Tweaks, Shield Statuses, Crosshair Addons

Shield Statuses i Crosshair Addons wymagają WalksyLib, która na rendererach Krypton Wrapper i GL4ES wywraca grę. Na tych rendererach launcher sam wyłącza te trzy mody, a po zmianie renderera włącza je z powrotem.

Entity Model Features, Entity Texture Features i 3D Skin Layers są w paczce, ale wyłączone, bo na słabszych telefonach mocno obniżają FPS. Można je włączyć w menedżerze modów w launcherze.

Ustawienia gry są przestawione pod telefon: zasięg renderowania 6 chunków, bez cieni, chmur i wygładzonego oświetlenia, gra renderuje się w 70% rozdzielczości ekranu. Wszystko da się zmienić w opcjach gry i w ustawieniach launchera.

## Sterowanie

| Przycisk | Co robi |
|---|---|
| joystick (lewa strona) | chodzenie; pchnięty do końca włącza bieg |
| Skok | spacja |
| Kucnij | włącza i wyłącza skradanie |
| Atak / Użyj | lewy / prawy przycisk myszy |
| Ekw. | ekwipunek |
| Wyrzuć | wyrzuca trzymany przedmiot |
| Widok | zmiana kamery (F5) |
| Czat | otwiera czat |
| Klaw. | pokazuje klawiaturę telefonu |
| Pauza | menu gry; w otwartym ekwipunku lub innym oknie zamyka je |
| UI | chowa i pokazuje wszystkie przyciski |

W menu gry stuknięcie klika dokładnie w miejscu palca. Przesuwanie palcem po pustej części ekranu obraca kamerę.

Mysz i klawiaturę można podłączyć przez przejściówkę OTG. Launcher je wykryje, schowa przyciski dotykowe i wtedy gra się jak na komputerze. Boczne przyciski myszy gra widzi jako Przycisk myszy 4 i 5, więc można je przypisać w Opcjach → Sterowanie.

Układ przycisków można zmienić w ustawieniach launchera (edytor układów).

## Budowanie

Potrzebne:

- JDK 21
- Android SDK z NDK (CI upstreamu używa 27.0.12077973)
- Rust (`rustup`) z celami Androida i `cargo-ndk` (`cargo install cargo-ndk`), bo moduł PetLib ma część w Ruście

Wersja testowa na telefon:

```
./gradlew :ZalithLauncher:assembleDebug -Darch=arm64
```

`-Darch` przyjmuje `arm64`, `arm`, `x86_64`, `x86` albo `all`. APK trafia do `ZalithLauncher/build/outputs/apk/`.

Logowanie kontem Microsoft wymaga Client ID aplikacji Azure: wpisz je do pliku `.oauth_client_id.txt` w katalogu głównym repozytorium albo ustaw zmienną `OAUTH_CLIENT_ID`. Bez niego działa tylko konto offline.

Wersja wydaniowa wymaga własnego klucza podpisu, który nie jest w repozytorium:

```
EMERALD_KEYSTORE=/ścieżka/do/klucza.jks STORE_PASSWORD=... KEY_PASSWORD=... \
  ./gradlew :ZalithLauncher:assembleRelease -Darch=arm64
```

Pliki Emerald:

- `emerald/build_mrpack.py` buduje paczkę modów (`ZalithLauncher/src/main/assets/emerald/emerald-1.21.11.mrpack`) z profilu Modrinth App
- `emerald/build_layout.py` generuje domyślny układ przycisków (`ZalithLauncher/src/main/assets/default_layout.json`). Po zmianie układu podbij `EMERALD_LAYOUT_VERSION` w `ControlManager.kt`, żeby trafił też do już zainstalowanych kopii.

## Licencja

Emerald Launcher to nieoficjalna modyfikacja [Zalith Launcher 2](https://github.com/ZalithLauncher/ZalithLauncher2) autorstwa MovTery i współtwórców. To nie jest oficjalna wersja Zalith Launcher. Silnik uruchamiania gry pochodzi z [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher).

Kod jest na licencji [GPL-3.0](LICENSE), z dodatkowymi warunkami autorów Zalith Launcher 2: zmieniona nazwa, zachowane informacje o prawach autorskich w aplikacji, bez ich regulaminu i polityki prywatności. Biblioteki zewnętrzne i ich licencje są w [THIRD_PARTY.md](THIRD_PARTY.md).

Minecraft jest znakiem towarowym Mojang AB. Launcher nie zawiera gry: pobiera ją z serwerów Mojang przy instalacji. Emerald nie jest powiązany z Mojang ani Microsoftem.

Emerald Launcher tworzy PoterCloud.
