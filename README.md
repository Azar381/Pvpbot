# PvP Practice Bot

A configurable sparring partner for **Minecraft Java Edition 1.21.11** using **Fabric**. Practice sword and axe PvP in your own world, tune the bot's behaviour, and track your session stats.

[![Build mod](https://github.com/Azar381/Pvpbot/actions/workflows/build.yml/badge.svg)](https://github.com/Azar381/Pvpbot/actions/workflows/build.yml)

## At a glance

| | |
|---|---|
| Minecraft | Java Edition 1.21.11 |
| Mod loader | Fabric |
| Latest project version | 1.0.0 |
| Runtime Java | 21 or newer |
| Required dependency | Fabric API for 1.21.11 |
| Menu key | Right Ctrl (editable in Options → Controls) |

## Features

- **Four difficulty presets:** Easy, Normal, Hard, and Insane.
- **Six bot loadouts:** Iron, Diamond Sword, Axe + Shield, Netherite, No Armor, and Copy My Gear.
- **Adjustable settings:** reach (2.0–4.0 blocks), bot health (10–100), reaction time, and movement speed (50%–150%).
- **Combat behaviours:** attack, shield defence, strafing, critical hits, W-tap, jump reset, and golden-apple use can be toggled independently.
- **Nobody dies mode:** a lethal hit during the practice round ends that round and resets both fighters, rather than ending the player's life.
- **Practice stats:** view rounds won/lost, hits, damage, blocks, and best combo.
- **In-game controls:** summon or remove the bot, reset a round, view stats, and get a kit from the menu.

## Requirements and compatibility

- Minecraft **Java Edition 1.21.11**.
- Fabric Loader **0.18.1 or newer**.
- Fabric API built for Minecraft **1.21.11**.
- Java **21 or newer** to run Minecraft.

This is a Fabric mod, not a server plugin. It works in singleplayer, LAN, and on Fabric servers. For multiplayer, install the mod on the Fabric server and on each player's client so they have the menu and keybind. **Paper, Spigot, and other Bukkit-based servers cannot load this Fabric mod.**

## Installation

1. Install Fabric Loader for Minecraft 1.21.11.
2. Download the PvP Practice Bot JAR and a matching Fabric API JAR.
3. Put both JAR files in your Minecraft `mods` folder.
4. Launch the Fabric 1.21.11 profile.

For a multiplayer Fabric server, install the mod and Fabric API in the server's `mods` folder too, then restart the server.

### Getting the JAR

When a build finishes, open the repository's **Actions** tab, select the successful **Build mod** workflow run, and download the `pvpbot-jar` artifact. Extract the ZIP to get `pvpbot-1.0.0.jar`.

- [GitHub Actions builds](https://github.com/Azar381/Pvpbot/actions)
- [GitHub Releases](https://github.com/Azar381/Pvpbot/releases)

A release page may be empty until a version is published there. The Actions artifact is the build download.

## How to use it

1. Join a world and switch to **Survival** mode.
2. Press **Right Ctrl** to open the PvP Practice Bot menu.
3. Choose a difficulty and bot kit, then adjust the sliders and toggles.
4. Select **Summon bot**. The bot appears nearby and a three-second countdown begins.
5. Fight, then use **Reset** for another round or **Stats** to review your session.

The menu key can be changed in **Options → Controls**. The menu does not pause the game.

### Difficulty presets

| Preset | Intended practice level |
|---|---|
| Easy | Slower reactions and more forgiving behaviour |
| Normal | Balanced sparring |
| Hard | Faster reactions and stronger defence |
| Insane | The most demanding preset |

The reach, reaction, and movement sliders can be adjusted after choosing a preset.

### Bot kits

| Kit | Equipment |
|---|---|
| Iron | Iron armour and sword |
| Diamond Sword | Diamond armour and sword |
| Axe + Shield | Diamond armour, sword, axe, and shield |
| Netherite | Netherite armour, sword, axe, and shield |
| No Armor | No armour and a stone sword |
| Copy My Gear | Copies your equipped armour, main-hand item, and off-hand item |

### Settings

| Setting | Purpose |
|---|---|
| Attack | Turn bot attacks on or off |
| Shield defence | Allow the bot to defend with a shield |
| Strafing | Allow side-to-side movement |
| Critical hits | Allow the bot to attempt critical hits |
| W-tap | Allow sprint-reset behaviour |
| Jump reset | Allow knockback-reset jumps |
| Golden apples | Allow the bot to heal with golden apples |
| Nobody dies | Reset the practice round when a fighter would otherwise die |

### Commands

The same main actions are available through chat:

| Command | Action |
|---|---|
| `/pvpbot summon` | Summon your practice bot |
| `/pvpbot remove` | Remove your bot |
| `/pvpbot reset` | Reset the current round |
| `/pvpbot stats` | Display practice statistics |
| `/pvpbot stats clear` | Clear your practice statistics |
| `/pvpbot kit` | Receive the selected kit |

On a dedicated server, `/pvpbot kit` only gives equipment to players in Creative mode. The **Copy My Gear** kit copies your equipment to the bot; it is not a separate item reward.

### A note about practice mode

The **Nobody dies** setting is intended to make repeated practice easier. It applies to the bot-versus-player round; it does not make unrelated hazards, commands such as `/kill`, or the void harmless. Armour and weapons can still take durability damage.

Statistics are kept for the current server session and are cleared when the server stops. They are not currently stored as permanent player records.

## Building from source

The Gradle project is inside the `pvpbot/` directory.

The GitHub Actions workflow builds with JDK 25 and Gradle 9.8.2. The compiled mod targets Java 21.

### Build locally

Install JDK 25, then run:

```bash
cd pvpbot
./gradlew build
```

On Windows, run:

```bat
cd pvpbot
gradlew.bat build
```

The built JAR is created in:

```
pvpbot/build/libs/
```

### Build on GitHub

The repository includes a GitHub Actions workflow at `.github/workflows/build.yml`. It runs on pushes and can also be started manually from the Actions tab using **Run workflow**.

## Troubleshooting

**The menu does not open**
- Check that the Fabric profile is running and the mod is in the correct `mods` folder.
- Check the keybind in **Options → Controls**. Right Ctrl may conflict with another keybind.

**The bot does not summon**
- Make sure the player is in Survival mode.
- In multiplayer, confirm that the mod and Fabric API are installed on the server.
- Confirm that the server is Fabric, not Paper or Spigot.

**The game reports a missing dependency**
- Install Fabric API for Minecraft 1.21.11.
- Make sure the Minecraft, Fabric Loader, and Fabric API versions match the requirements above.

## Project layout

```
.
├── .github/
│   └── workflows/
│       └── build.yml
└── pvpbot/
    ├── src/
    │   └── main/
    │       ├── java/
    │       └── resources/
    ├── build.gradle
    ├── gradle/
    ├── gradlew
    └── gradlew.bat
```

## Contributing

Bug reports, suggestions, and pull requests are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request. Use the issue templates to report bugs or suggest features.

## License

This project is licensed under the [MIT License](LICENSE).
