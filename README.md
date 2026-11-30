# EasyTags (Fabric 1.21.4)

Patrz na gracza (do 30 bloków), a po prawej od celownika zobaczysz:
- nick i nazwę setu zbroi (np. Netherite 4/4),
- zbroję + offhand,
- cały pasek (9 slotów) z ilością itemów i wytrzymałością,
- listę enchantów każdego itemu.

Kreska (żółta linia) prowadzi do gracza, na którego patrzysz.
Klawisz V włącza/wyłącza cały mod, B tylko kreskę (zmienisz w Sterowanie).

Mod musi być na serwerze i u klienta, żeby widzieć cały pasek.
Bez moda na serwerze widać tylko zbroję i itemy w rękach.

## Budowanie
Wymaga Javy 21.
    gradle wrapper --gradle-version 8.12
    ./gradlew build
Gotowy jar: build/libs/easytags-1.0.0.jar
