# Natural Motion Blur - Forge 1.20.1 port

Single self-contained jar. No Satin, Cloth Config, YACL or Fabric API required.
Needs: Minecraft 1.20.1 + Forge 47.x, Java 17.

## Build the jar
Option A (local): install JDK 17 and Gradle 8.1.1, then in this folder run
    gradle build
Option B (no install): push this folder to a GitHub repo; the included workflow
(.github/workflows/build.yml) builds it and attaches the jar as an artifact.

Result: build/libs/naturalmotionblur-1.3.0+mc1.20.1-forge.jar  -> drop into .minecraft/mods

## Use
- Toggle key: B (rebind in Controls)
- Config screen: Mods > Natural Motion Blur > Config, or /motionblur
- /mb <strength> sets the strength

Original mod by ItsPasi (LGPL-3.0). This port keeps the same license.
