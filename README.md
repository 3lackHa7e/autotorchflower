<p align="center">
  <img src="src/main/resources/assets/autotorchflower/icon.png" width="128" alt="Auto Torchflower Farm Logo">
</p>

<h1 align="center">Auto Torchflower Farm</h1>

<p align="center">
  Client-side Fabric mod for <strong>Minecraft 26.2</strong> that automatically harvests fully grown Torchflowers on farmland and replants Torchflower Seeds in a loop.
</p>

## Features

- **Safe mature-only harvesting:** Only breaks fully grown `Torchflower` blocks standing on `Farmland` (immature crop stages and decorative flowers on grass/dirt are ignored).
- **Automatic replanting:** Replants `Torchflower Seeds` onto any empty farmland block within reach (`4`-block horizontal radius, `2`-block vertical range, `4.5`-block reach).
- **Inventory seed pulling:** Checks your offhand first, then your hotbar, and automatically pulls more seeds from your main inventory (slots `9`–`35`) into an empty hotbar slot—or swaps with your currently selected slot if the hotbar is full.
- **Pauses safely:** Pauses automatically while a menu or container screen (chest, crafting table, inventory, etc.) is open, or when you run out of seeds (showing a status reminder every 5 seconds until seeds are available again).
- **Action pacing & status HUD:** Uses a short `0.2s` (`4`-tick) delay between actions and shows ON/OFF and status updates above the hotbar.

> **Vanilla Torchflower note:** In vanilla Minecraft, breaking a fully grown Torchflower drops **1 Torchflower** and **no seeds**. For an endless loop, supply seeds via Sniffers, a custom datapack/server plugin, or a recipe mod.

## Requirements

- **Minecraft:** `26.2`
- **Fabric Loader:** `>=0.19.3`
- **Fabric API:** Compatible `26.2` build (for example, `0.161.2+26.2`)
- **Java:** `25`

## Installation

1. Download the latest `autotorchflower-*.jar` from the [Releases](https://github.com/3lackHa7e/autotorchflower/releases) page *(do not download `-sources.jar`)*.
2. Make sure **Fabric Loader** and **Fabric API** for Minecraft `26.2` are installed.
3. Place both `.jar` files into your `.minecraft/mods` folder (Windows: press `Win + R` and enter `%appdata%\.minecraft\mods`).
4. Launch Minecraft with your Fabric `26.2` profile.

## Usage

- Stand near your farmland plot with **Torchflower Seeds** anywhere in your inventory, hotbar, or offhand.
- Press **`O`** to toggle Auto Torchflower **ON** or **OFF**.
- You can rebind the toggle key in **Options → Controls → Key Binds** under **Auto Torchflower**.

*(Check multiplayer server rules before using automation mods online.)*

## Building from Source

Requires **JDK 25** and **Gradle 9.8.0+**:

```bash
gradle build
```

The compiled mod JAR is generated at `build/libs/autotorchflower-1.0.0.jar`.

## License

MIT
