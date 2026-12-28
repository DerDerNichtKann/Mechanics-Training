# Mechanics Training

Client-seitige Fabric-Mod, die PvP-Mechaniken in Ticks misst und die Entwicklung über die Zeit zeigt. Minecraft 1.21 bis 26.4.1.

## Alle Jars bauen

In IntelliJ oben die Run-Konfiguration **Alle Jars bauen** starten, oder:

```sh
./gradlew buildAllJars
```

Danach liegt pro Version ein Ordner unter `dist/<version>/` mit genau den Jars für den `mods`-Ordner: die Mod, Fabric API, Mod Menu und Placeholder API. In `dist/all/` liegen außerdem die Mod-Jars aller Versionen zusammen. Zum Bauen wird JDK 25 gebraucht.

Nur eine Version: `./gradlew :1.21.11:collectJars`

## Aufbau

| Ordner | Inhalt |
| --- | --- |
| `core/` | Erkennung, Statistik, Speicherung und Oberfläche, ohne Minecraft-Code, mit Tests |
| `mod/` | Anbindung an Minecraft und Mixins |
| `compat/` | Kleine Varianten für API-Unterschiede zwischen den Versionen |
| `versions/<version>/` | Abhängigkeiten je Minecraft-Version |
| `gradle/version.gradle` | Legt fest, welche Varianten eine Version nutzt |
| `modrinth/` | Beschreibung und Bilder für die Projektseite |

Eine neue Minecraft-Version hinzufügen: `versions/<version>/gradle.properties` anlegen und bei Bedarf in `gradle/version.gradle` eine Variante ergänzen.

## Daten

Statistik und Einstellungen liegen in `~/.mechanicstraining/` und werden von allen Minecraft-Versionen gemeinsam genutzt.

## Lizenz

All rights reserved.
