# Rex's Adventure

A 2D side-scrolling platformer for Android. Rex explores four worlds with a bird that fetches coins and a monkey that fights beside him.

## Features
- Worlds: Brick Kingdom, Green Jungle, Our Village, Night Cave (levels then repeat with faster enemies)
- Running, variable-height jumps, rolling, ledge grabbing, wall running, rope swinging and climbing
- Punch/kick/spin combo with a wooden sword, flying kick, slingshot
- Snakes, spiders, bats, boars, axe-throwing guards and a boar boss
- Crushers, swinging blades, spikes, water, springs, switch-operated gates, breakable barrels
- Time freeze, regenerating health, 3 lives with checkpoints, coin shop, saved progress

## Controls
| Button | Action |
|---|---|
| ◀ ▶ | Move |
| JUMP | Jump (hold for higher), climb, wall run, leave a swinging rope |
| HIT | Attack combo, deflect axes, smash barrels |
| SLING | Shoot a stone |
| ROLL | Dodge, or drop from a ledge |
| TIME | Freeze enemies, traps and ropes (limited charges) |
| II | Pause |

Collect every ring (and beat the boss) to open the exit.

## Technology
- **Engine:** none. Native Android, drawn with `android.graphics.Canvas`
- **Language:** Java (compiled with `--release 8`), no external libraries
- **Art:** drawn in code at run time; there are no sprite sheets, scene files or animation files
- **Audio:** four synthesised WAV files played with `SoundPool`
- **Saves:** `SharedPreferences`
- minSdk 21 (Android 5.0), targetSdk 34

## Building
Requirements: JDK 17 or newer, Android `aapt`, `zipalign`, `apksigner`, an `android.jar` (API 23 or newer), and `dalvik-exchange` or `d8`.

On Ubuntu/Debian:

    sudo apt install default-jdk-headless aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
    ./build.sh

With the Android SDK instead, put a `build-tools/<version>` folder on your `PATH` and set `ANDROID_HOME` (that route has not been tested). The script has been tested only with the Ubuntu packages. There is no Gradle project.

The result is `build/RexsAdventure.apk`. It is signed with a local debug key, so it will not install over a copy signed with a different key; uninstall that copy first (this erases saved progress).

Release signing: `KEYSTORE=/path/key.jks ALIAS=name KS_PASS=... ./build.sh`. Never commit the key.

## Project layout
    app/src/main/AndroidManifest.xml
    app/src/main/java/com/mirex/rex/Main.java   all game code
    app/src/main/res/                           icon and sounds
    tools/make_assets.py                        regenerates icon and sounds (boom.wav differs slightly: random noise)
    docs/                                       architecture and roadmap
    build.sh

## Credits
Created by Mirex, developed with AI assistance (Claude by Anthropic). Gameplay ideas were inspired by classic platformers such as Nokia's Bounce and Prince of Persia. This project is not affiliated with or endorsed by their owners and contains none of their code or assets.

## Licence
MIT. See [LICENSE](LICENSE) and [THIRD_PARTY.md](THIRD_PARTY.md).
