# PROXY CLIENT (Minecraft 1.21.4)

Projekt źródłowy moda Fabric dla Minecraft 1.21.4 / Java 21.

## Budowanie
Wymagane: JDK 21 oraz Gradle 8.11.
W katalogu `PROXY-CLIENT` uruchom:
```bash
gradle build
```
Gotowy plik JAR powinien pojawić się w `build/libs/`.

## Zmiany w tej wersji źródłowej
- NameTags: większy napis, wyższe położenie i ciemniejsze tło; opcje nicku, pingu i podglądu zbroi pozostają niezależne.
- ESP i Aura pozostają osobnymi modułami; ramka Box jest przypisana do celu Aury.
- Freecam: domyślny bind F6; WASD, Spacja i Shift sterują kamerą, Sprint zwiększa prędkość.
- PROXY Scan ma osobną pozycję nawigacji pod zakładkami klienta, a nie pośród zwykłych modułów.
- Siatka kart przechodzi z 2 do 3 kolumn po zwiększeniu skali GUI.

Uwaga: archiwum zawiera kod źródłowy. Kompilacja i test w grze muszą zostać wykonane lokalnie lub w CI; nie dołączono przetestowanego pliku JAR.
