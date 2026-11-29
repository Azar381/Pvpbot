# PvP Practice Bot (Fabric, Minecraft 1.21.11)

Summon a sparring bot that attacks and defends. Press **Right Ctrl** to open the menu.

> This is source code. It has to be built into a `.jar` once (see below).

## Build it

### Option A: on GitHub (nothing to install, works from any device with a browser)
1. Create a free GitHub account and a new repository.
2. Unzip this project. In the repository choose **Add file > Upload files** and drag in
   everything **inside** the `pvpbot` folder, then commit.
3. Folders starting with a dot are often hidden. If `.github` did not upload, choose
   **Add file > Create new file**, name it `.github/workflows/build.yml`, paste the contents
   of that file, and commit.
4. Open the **Actions** tab and wait for "Build mod" to finish.
5. Open the finished run and download **pvpbot-jar**. Unzip it. The mod is `pvpbot-1.0.0.jar`.

If the run fails, open the red step and copy the error lines (they usually start with `error:`).

### Option B: on your computer
Install JDK 25, open a terminal in this folder and run `./gradlew build`
(Windows: `gradlew.bat build`). The jar appears in `build/libs/`.
The first build downloads a lot and takes several minutes.

## Install
1. Install **Fabric Loader** for Minecraft **1.21.11**.
2. Put **Fabric API** (the 1.21.11 version) and `pvpbot-1.0.0.jar` in your `mods` folder.
3. Start the game and open a world.

Works in singleplayer, in a LAN world, or on a **Fabric** server (mod on the server and on
each player's game). It does **not** work on Paper, Spigot or other plugin servers.

## Use
Be in **Survival** mode, press Right Ctrl, choose your options, click **Summon bot**.
A 3 second countdown starts the fight. The key can be changed in Options > Controls.

| Menu item | What it does |
|---|---|
| Difficulty | Easy, Normal, Hard, Insane. Also sets reach, reaction and speed |
| Bot kit | Iron, Diamond Sword, Axe + Shield, Netherite, No Armor, Copy My Gear |
| Reach / Bot health | 2.0 to 4.0 blocks / 10 to 100 |
| Reaction / Move speed | How fast it responds / 50% to 150% |
| Attack | OFF turns the bot into a training dummy |
| Shield defence | Raises its shield against your charged attacks (kits with a shield) |
| Strafing | Circles left and right |
| Critical hits | Jumps and hits on the way down |
| W-tap | Resets sprint for more knockback |
| Jump reset | Jumps when hit to reduce knockback |
| Golden apples | Eats up to 3 per round when low |
| Nobody dies | A lethal hit from the fight ends the round and heals both of you |
| Reset / Stats / Get kit | New round / score, hits, damage, combos / gives you the bot's kit |

A bot with an axe also switches to it to break your shield. Hit its shield with an axe to
disable it for 5 seconds.

Commands (same as the buttons): `/pvpbot summon`, `remove`, `reset`, `stats`,
`stats clear`, `kit`.

**Tip:** turn "Nobody dies" off only if you accept losing your items when you die.
Fighting also wears down your armour and weapons.

## Change things
- Difficulty numbers: `src/main/java/com/pvpbot/logic/Difficulty.java`
- Kit items: `src/main/java/com/pvpbot/entity/BotLoadout.java`
- Fighting behaviour: `src/main/java/com/pvpbot/logic/BotBrain.java`
