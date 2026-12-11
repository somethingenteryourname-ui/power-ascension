# Power Ascension

A superpower progression mod for **Minecraft 1.21.11 (Fabric)**, made for single-player survival.

You pick one weak **starter power** the first time you join. As you play you craft **better powers** and **Amplifiers** that level them up. There are **24 powers**, each with **two abilities** and big, colorful particle animations. Some are very destructive, others are just very useful.

## Install

1. Install **Fabric Loader** for 1.21.11 and put **Fabric API** (for 1.21.11) in your `mods` folder.
2. Put `power-ascension-1.0.0.jar` in your `mods` folder.
3. Start a survival world. A screen pops up asking you to choose your starter power.

## Controls (change them in Options > Controls > Power Ascension)

| Key | What it does |
|---|---|
| **R** | Primary ability of your selected power |
| **G** | Secondary ability of your selected power |
| **V** | Switch to your next power (sneak + V = previous) |
| **K** | Open the powers menu (all 24 powers, click one you own to select it) |

The panel in the bottom-left shows your selected power, its level (stars) and both cooldowns.

## How progression works

* **Absorb a power:** craft its **Crystal** and right-click it. You keep powers forever (even when you die).
* **Level up (1 to 5):** select the power, then right-click a **Power Amplifier**. Amplifier I takes a power from level 1 to 2, II from 2 to 3, III from 3 to 4, IV from 4 to 5. Each level gives about +25% damage, +12% range, +15% duration and -8% cooldown.
* **All recipes show up in your recipe book** as soon as you join.

## Recipe pictures

See the [recipes](recipes) folder for a picture of every recipe, grouped by tier.

## Crafting materials


**Power Shard (x2)**
```
Amethyst Shard | Redstone | Amethyst Shard
Redstone | Diamond | Redstone
Amethyst Shard | Redstone | Amethyst Shard
```

**Infused Core**
```
Power Shard | Gold Block | Power Shard
Gold Block | Diamond Block | Gold Block
Power Shard | Gold Block | Power Shard
```

**Ascended Heart**
```
Infused Core | Netherite Ingot | Infused Core
Netherite Ingot | Nether Star | Netherite Ingot
Infused Core | Netherite Ingot | Infused Core
```

**Cosmic Singularity**
```
Echo Shard | Nether Star | Echo Shard
Echo Shard | Ascended Heart | Echo Shard
Echo Shard | Nether Star | Echo Shard
```

**Power Amplifier I**
```
Lapis Block | Power Shard | Lapis Block
Power Shard | Diamond Block | Power Shard
Lapis Block | Power Shard | Lapis Block
```

**Power Amplifier II**
```
Power Shard | Infused Core | Power Shard
Emerald Block | Diamond Block | Emerald Block
Power Shard | Infused Core | Power Shard
```

**Power Amplifier III**
```
Netherite Ingot | Infused Core | Netherite Ingot
Infused Core | Diamond Block | Infused Core
Netherite Ingot | Infused Core | Netherite Ingot
```

**Power Amplifier IV**
```
Echo Shard | Nether Star | Echo Shard
Ascended Heart | Netherite Block | Ascended Heart
Echo Shard | Nether Star | Echo Shard
```


## The 24 powers

Cooldowns are at level 1.


### Starter (pick 1 free, or craft the others: cheap)

**Ember** - A small spark of fire.  
- **R: Fire Bolt** (1s) - Shoot a blazing bolt that sets targets on fire.  
- **G: Heat Wave** (6s) - Release a ring of fire that burns nearby enemies.

**Ember Crystal recipe**
```
Blaze Rod | Power Shard | Blaze Rod
Power Shard | Magma Block | Power Shard
Blaze Rod | Power Shard | Blaze Rod
```

**Gale** - Command a light breeze.  
- **R: Wind Dash** (2s) - Dash forward on a gust of wind. No fall damage.  
- **G: Gust Burst** (5s) - Blast everything around you away.

**Gale Crystal recipe**
```
Feather | Power Shard | Feather
Power Shard | Breeze Rod | Power Shard
Feather | Power Shard | Feather
```

**Stoneskin** - Your skin hardens like rock.  
- **R: Harden** (15s) - Turn your skin to stone: big damage resistance, a little slower.  
- **G: Tremor** (6s) - Stomp the ground, hurting and launching nearby enemies.

**Stoneskin Crystal recipe**
```
Iron Ingot | Power Shard | Iron Ingot
Power Shard | Obsidian | Power Shard
Iron Ingot | Power Shard | Iron Ingot
```

**Spark** - Crackling static electricity.  
- **R: Zap** (1s) - Zap what you look at. The bolt can jump to nearby enemies.  
- **G: Static Charge** (12s) - Gain speed and zap enemies that get close.

**Spark Crystal recipe**
```
Copper Block | Power Shard | Copper Block
Power Shard | Lightning Rod | Power Shard
Copper Block | Power Shard | Copper Block
```

**Verdant** - The quiet strength of nature.  
- **R: Mend** (10s) - Heal yourself with nature's energy.  
- **G: Growth Pulse** (8s) - Make the crops and plants around you grow.

**Verdant Crystal recipe**
```
Bone Block | Power Shard | Bone Block
Power Shard | Moss Block | Power Shard
Bone Block | Power Shard | Bone Block
```


### Adept (uses an Infused Core)

**Blink** - Fold space and step through it.  
- **R: Blink** (3s) - Teleport to where you are looking.  
- **G: Recall** (10s) - Snap back to where you were before your last Blink (within 30s).

**Blink Crystal recipe**
```
Ender Pearl | Power Shard | Ender Pearl
Power Shard | Infused Core | Power Shard
Ender Pearl | Ender Eye | Ender Pearl
```

**Magnetism** - Bend the pull of metal and matter.  
- **R: Vacuum** (5s) - Pull every dropped item and XP orb nearby straight to you.  
- **G: Repulse** (7s) - Throw every creature around you far away.

**Magnetism Crystal recipe**
```
Iron Block | Power Shard | Iron Block
Power Shard | Infused Core | Power Shard
Iron Block | Lodestone | Iron Block
```

**Frost** - Winter answers your call.  
- **R: Ice Lance** (2s) - Hurl a spear of ice that freezes and slows its target.  
- **G: Frost Nova** (10s) - Freeze everything around you. Water turns to ice, lava to obsidian.

**Frost Crystal recipe**
```
Blue Ice | Power Shard | Blue Ice
Power Shard | Infused Core | Power Shard
Blue Ice | Powder Snow Bucket | Blue Ice
```

**Shadow** - Become one with the dark.  
- **R: Vanish** (20s) - Turn invisible and fast. Monsters lose track of you.  
- **G: Shadow Strike** (5s) - Teleport behind your target and strike from the dark.

**Shadow Crystal recipe**
```
Phantom Membrane | Power Shard | Phantom Membrane
Power Shard | Infused Core | Power Shard
Phantom Membrane | Echo Shard | Phantom Membrane
```

**Tidecaller** - The ocean fights for you.  
- **R: Ocean's Blessing** (30s) - Breathe and swim like a sea creature, and see underwater.  
- **G: Tidal Wave** (8s) - Send a crashing wave forward that sweeps enemies away and puts out fires.

**Tidecaller Crystal recipe**
```
Prismarine Crystals | Power Shard | Prismarine Crystals
Power Shard | Infused Core | Power Shard
Prismarine Crystals | Heart Of The Sea | Prismarine Crystals
```


### Legendary (uses an Ascended Heart)

**Void Rift** - Tear a hole in reality. Very destructive!  
- **R: Black Hole** (30s) - Open a black hole that drags in mobs, items and blocks, then implodes.  
- **G: Void Step** (8s) - Phase through walls: teleport up to 48 blocks ahead.

**Void Rift Crystal recipe**
```
Crying Obsidian | Ascended Heart | Crying Obsidian
Power Shard | Dragon Breath | Power Shard
Crying Obsidian | Power Shard | Crying Obsidian
```

**Solar** - The burning light of the sun. Melts blocks!  
- **R: Solar Beam** (25s) - Charge up, then fire a huge laser that follows your aim and melts through blocks.  
- **G: Sunflare** (20s) - A blinding flash: enemies are blinded and marked, undead burst into flames.

**Solar Crystal recipe**
```
Gold Block | Ascended Heart | Gold Block
Power Shard | Beacon | Power Shard
Gold Block | Power Shard | Gold Block
```

**Phoenix** - Wings of fire and life after death.  
- **R: Wings of Fire** (45s) - Grow burning wings and fly freely for a while.  
- **G: Rebirth** (90s) - For a minute, if you would die you burst back to life in a fire nova.

**Phoenix Crystal recipe**
```
Blaze Rod | Ascended Heart | Blaze Rod
Power Shard | Elytra | Power Shard
Blaze Rod | Power Shard | Blaze Rod
```

**Chronos** - Master of time.  
- **R: Time Stop** (35s) - Freeze every enemy and arrow around you in time.  
- **G: Haste of Ages** (45s) - Move, mine and fight at unnatural speed.

**Chronos Crystal recipe**
```
Clock | Ascended Heart | Clock
Power Shard | Recovery Compass | Power Shard
Clock | Power Shard | Clock
```

**Titan** - Grow into a giant.  
- **R: Titan Form** (60s) - Grow huge: more hearts, more damage, longer reach, climb blocks.  
- **G: Titan Stomp** (10s) - Stomp with crushing force. Much stronger in Titan Form.

**Titan Crystal recipe**
```
Iron Block | Ascended Heart | Iron Block
Power Shard | Heavy Core | Power Shard
Iron Block | Power Shard | Iron Block
```


### Mythic (uses a Cosmic Singularity + 2 Nether Stars)

**Supernova** - Become a dying star. Wipes out everything around you!  
- **R: Supernova** (30s) - Rise up, charge the power of a star and detonate. Enormous blast, you take no damage.  
- **G: Star Aegis** (20s) - A star-shield bubble: massive protection, orbiting stars fire beams and reflect arrows.

**Supernova Crystal recipe**
```
End Crystal | Nether Star | End Crystal
Netherite Block | Cosmic Singularity | Netherite Block
End Crystal | Nether Star | End Crystal
```

**Cataclysm** - Rain fire from the sky. Wrecks the land!  
- **R: Meteor Storm** (25s) - Darken the sky and rain flaming meteors on your target, ending with one giant extinction meteor.  
- **G: Earth Rend** (12s) - Split the earth: a glowing fissure races forward, erupting in explosions and pillars of fire.

**Cataclysm Crystal recipe**
```
Fire Charge | Nether Star | Fire Charge
Netherite Block | Cosmic Singularity | Netherite Block
Fire Charge | Nether Star | Fire Charge
```

**Ascendant** - Become a god for a while.  
- **R: Ascension** (45s) - Descend in a pillar of light: golden wings, a halo, flight and godlike strength. Smites monsters near you.  
- **G: Judgment** (15s) - Pillars of holy light and lightning smite every monster in a huge area.

**Ascendant Crystal recipe**
```
Totem Of Undying | Nether Star | Totem Of Undying
Beacon | Cosmic Singularity | Beacon
Totem Of Undying | Nether Star | Totem Of Undying
```


### Master (uses 2 Infused Cores)

**Inferno** - Living, roaring fire.  
- **R: Fireball Barrage** (5s) - Launch a volley of exploding fireballs.  
- **G: Flame Pillars** (12s) - Pillars of fire erupt under every enemy near you.

**Inferno Crystal recipe**
```
Blaze Rod | Infused Core | Blaze Rod
Power Shard | Ghast Tear | Power Shard
Blaze Rod | Infused Core | Blaze Rod
```

**Tempest** - The storm obeys you.  
- **R: Call Lightning** (3s) - Bring a lightning bolt down where you aim.  
- **G: Thunderstorm** (20s) - Summon a storm that strikes every enemy around you.

**Tempest Crystal recipe**
```
Lightning Rod | Infused Core | Lightning Rod
Power Shard | Trident | Power Shard
Lightning Rod | Infused Core | Lightning Rod
```

**Quake** - Shake the earth itself. Breaks blocks!  
- **R: Earthshatter** (6s) - A shockwave tears forward through the ground, launching enemies.  
- **G: Seismic Slam** (15s) - Leap up and crash down, blasting a crater around you.

**Quake Crystal recipe**
```
Tnt | Infused Core | Tnt
Power Shard | Anvil | Power Shard
Tnt | Infused Core | Tnt
```

**Excavator** - Tunnels and ores, instantly.  
- **R: Bore** (3s) - Drill a big tunnel where you look. Drops go into your inventory.  
- **G: Ore Blast** (15s) - Rip every ore near you out of the ground and into your inventory.

**Excavator Crystal recipe**
```
Diamond Pickaxe | Infused Core | Diamond Pickaxe
Power Shard | Diamond Block | Power Shard
Diamond Pickaxe | Infused Core | Diamond Pickaxe
```

**Life Bloom** - Overflowing life force.  
- **R: Rejuvenate** (20s) - Fully heal, cleanse bad effects, fill hunger and gain extra hearts.  
- **G: Sanctuary** (30s) - Create a holy garden: heals you, burns monsters, grows crops.

**Life Bloom Crystal recipe**
```
Golden Apple | Infused Core | Golden Apple
Power Shard | Totem Of Undying | Power Shard
Golden Apple | Infused Core | Golden Apple
```

**Gravity** - Up and down are yours to decide.  
- **R: Gravity Well** (8s) - Lift every enemy into the air... then slam them down.  
- **G: Anti-Gravity** (15s) - Launch upward. Float, leap huge distances and never take fall damage.

**Gravity Crystal recipe**
```
Shulker Shell | Infused Core | Shulker Shell
Power Shard | End Crystal | Power Shard
Shulker Shell | Infused Core | Shulker Shell
```


## Effects and sounds

Mythic powers use real 3D effects instead of only particles: glowing flares, expanding shockwave rings, pillars of light, lightning bolts, golden wings and a halo, and flaming rock meteors that tumble out of the sky. They also have their own sounds (supernova blast, meteor whoosh and impact, earth splitting, holy choir). It's all built into the mod, so you don't need a separate resource pack. Your own Mythic explosions, fire and lightning can't hurt you.

## Commands

* `/powers list` - see your powers and levels.
* With cheats on: `/powers grant <power> [level]`, `/powers reset`, `/powers nocooldown` (great for trying every power).

## Notes

* Destructive powers (Quake, Void Rift, Solar, Supernova, Cataclysm, Inferno) **break blocks**. They never touch chests or other blocks with storage, or bedrock.
* Area attacks only hit **monsters** (and mobs attacking you). Your tamed pets and villagers are safe.
* Excavator drops go straight into your inventory and use your held tool's Fortune / Silk Touch.

## Building it yourself

Push this folder to GitHub: the included workflow (`.github/workflows/build.yml`) builds the jar automatically. Download it from the run's **Artifacts**. Or run `gradle build` with Java 21; the jar ends up in `build/libs/`.
