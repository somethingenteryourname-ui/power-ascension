# Power Ascension

A superpower progression mod for **Minecraft 1.21.11 (Fabric)**, made for single-player survival.

You pick one weak **starter power** the first time you join. As you play you craft **better powers** and **Amplifiers** that level them up. There are **38 powers**, each with **four abilities** and big, colorful particle animations. Some are very destructive, others are just very useful.

## Install

1. Install **Fabric Loader** for 1.21.11 and put **Fabric API** (for 1.21.11) in your `mods` folder.
2. Put `power-ascension-1.0.0.jar` in your `mods` folder.
3. Start a survival world. A screen pops up asking you to choose your starter power.

## Controls (change them in Options > Controls > Power Ascension)

| Key | What it does |
|---|---|
| **R** | Primary ability of your selected power |
| **G** | Secondary ability of your selected power |
| **Z** | Third ability (unlocks at power level 2) |
| **H** | Ultimate ability (unlocks at power level 4) |
| **X** | Final ability (unlocks at power level 5, only on powers that have one) |
| **V** | Switch to your next power (sneak + V = previous) |
| **K** | Open the powers menu (all 38 powers, click one you own to select it) |

The panel in the bottom-left shows your selected power, its level (stars) and both cooldowns.

## How progression works

* **Absorb a power:** craft its **Crystal** and right-click it. You keep powers forever (even when you die).
* **Level up (1 to 5):** select the power, then right-click a **Power Amplifier**. Amplifier I takes a power from level 1 to 2, II from 2 to 3, III from 3 to 4, IV from 4 to 5. Each level gives about +25% damage, +12% range, +15% duration and -8% cooldown.
* **More abilities as you level up:** level 2 unlocks the 3rd ability, level 4 unlocks the Ultimate.
* **Mastery (0 to 50):** every power has its own Mastery. It goes up when you use the power (about 1 XP per second of cooldown), when the power kills something (+10, or +60 for big mobs), and slowly while it's your selected power. Each Mastery level gives that power **+5% damage**, +1% range and duration, and -0.8% cooldown. At Mastery 50 (Transcendent) a power does **3.5x damage**. Titles: Novice, Apprentice (5), Adept (10), Expert (20), Master (30), Grandmaster (40), Transcendent (50).
* **Cooldowns never end before an effect does:** if an ability lasts 60 seconds, its cooldown is at least 65 seconds.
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


## The 38 powers

Every power has **4 abilities**. You start with 2; the **3rd unlocks at power level 2** and the **Ultimate at level 4**. Cooldowns below are at level 1 with no Mastery.


### Starter (pick 1 free, craft the others: cheap) - 5 powers

**Ember** - A small spark of fire.  
- **R: Fire Bolt** (1s) - Shoot a blazing bolt that sets targets on fire.  
- **G: Heat Wave** (6s) - Release a ring of fire that burns nearby enemies.  
- **Z (Lv 2): Flame Dash** (6s) - Dash forward in a burst of fire, burning anything you pass.  
- **H (Lv 4): Ember Storm** (30s) - Rain fire bolts down on every enemy around you.  
```
Blaze Rod | Power Shard | Blaze Rod
Power Shard | Magma Block | Power Shard
Blaze Rod | Power Shard | Blaze Rod
```

**Gale** - Command a light breeze.  
- **R: Wind Dash** (2s) - Dash forward on a gust of wind. No fall damage.  
- **G: Gust Burst** (5s) - Blast everything around you away.  
- **Z (Lv 2): Updraft** (8s) - Launch yourself and nearby enemies into the sky. You float down safely.  
- **H (Lv 4): Cyclone** (30s) - Summon a tornado where you aim that sucks enemies in and flings them.  
```
Feather | Power Shard | Feather
Power Shard | Breeze Rod | Power Shard
Feather | Power Shard | Feather
```

**Stoneskin** - Your skin hardens like rock.  
- **R: Harden** (15s) - Turn your skin to stone: big damage resistance, a little slower.  
- **G: Tremor** (6s) - Stomp the ground, hurting and launching nearby enemies.  
- **Z (Lv 2): Boulder Toss** (5s) - Hurl a heavy boulder that smashes and knocks enemies back.  
- **H (Lv 4): Golem Form** (45s) - Become a stone golem: huge protection and strength, and you stomp as you walk.  
```
Iron Ingot | Power Shard | Iron Ingot
Power Shard | Obsidian | Power Shard
Iron Ingot | Power Shard | Iron Ingot
```

**Spark** - Crackling static electricity.  
- **R: Zap** (1s) - Zap what you look at. The bolt can jump to nearby enemies.  
- **G: Static Charge** (12s) - Gain speed and zap enemies that get close.  
- **Z (Lv 2): Ball Lightning** (8s) - A slow orb of lightning that zaps every enemy near its path.  
- **H (Lv 4): Overcharge** (45s) - For a while, lightning jumps from you to nearby enemies again and again.  
```
Copper Block | Power Shard | Copper Block
Power Shard | Lightning Rod | Power Shard
Copper Block | Power Shard | Copper Block
```

**Verdant** - The quiet strength of nature.  
- **R: Mend** (10s) - Heal yourself with nature's energy.  
- **G: Growth Pulse** (8s) - Make the crops and plants around you grow.  
- **Z (Lv 2): Thorn Snare** (10s) - Roots burst from the ground where you aim, trapping and hurting enemies.  
- **H (Lv 4): Bloom Field** (45s) - A field of flowers heals you, grows crops and hurts monsters inside.  
```
Bone Block | Power Shard | Bone Block
Power Shard | Moss Block | Power Shard
Bone Block | Power Shard | Bone Block
```


### Adept (uses an Infused Core) - 6 powers

**Blink** - Fold space and step through it.  
- **R: Blink** (3s) - Teleport to where you are looking.  
- **G: Recall** (10s) - Snap back to where you were before your last Blink (within 30s).  
- **Z (Lv 2): Blink Strike** (8s) - Blink from enemy to enemy, striking up to three of them.  
- **H (Lv 4): Phase Storm** (35s) - Flicker between every enemy nearby, hitting each one, then return.  
```
Ender Pearl | Power Shard | Ender Pearl
Power Shard | Infused Core | Power Shard
Ender Pearl | Ender Eye | Ender Pearl
```

**Magnetism** - Bend the pull of metal and matter.  
- **R: Vacuum** (5s) - Pull every dropped item and XP orb nearby straight to you.  
- **G: Repulse** (7s) - Throw every creature around you far away.  
- **Z (Lv 2): Iron Maiden** (12s) - Yank every enemy into one spot in front of you and crush them together.  
- **H (Lv 4): Polarity** (45s) - A magnetic field: arrows bounce away, enemies are pushed back, items fly to you.  
```
Iron Block | Power Shard | Iron Block
Power Shard | Infused Core | Power Shard
Iron Block | Lodestone | Iron Block
```

**Frost** - Winter answers your call.  
- **R: Ice Lance** (2s) - Hurl a spear of ice that freezes and slows its target.  
- **G: Frost Nova** (10s) - Freeze everything around you. Water turns to ice, lava to obsidian.  
- **Z (Lv 2): Ice Wall** (15s) - Raise a wall of ice in front of you. It melts after a while.  
- **H (Lv 4): Blizzard** (45s) - A raging blizzard freezes, slows and hurts every enemy around you.  
```
Blue Ice | Power Shard | Blue Ice
Power Shard | Infused Core | Power Shard
Blue Ice | Powder Snow Bucket | Blue Ice
```

**Shadow** - Become one with the dark.  
- **R: Vanish** (20s) - Turn invisible and fast. Monsters lose track of you.  
- **G: Shadow Strike** (5s) - Teleport behind your target and strike from the dark.  
- **Z (Lv 2): Smoke Bomb** (12s) - A cloud of darkness blinds enemies while you turn invisible.  
- **H (Lv 4): Thousand Cuts** (40s) - Shadow blades slash random enemies around you over and over.  
```
Phantom Membrane | Power Shard | Phantom Membrane
Power Shard | Infused Core | Power Shard
Phantom Membrane | Echo Shard | Phantom Membrane
```

**Tidecaller** - The ocean fights for you.  
- **R: Ocean's Blessing** (30s) - Breathe and swim like a sea creature, and see underwater.  
- **G: Tidal Wave** (8s) - Send a crashing wave forward that sweeps enemies away and puts out fires.  
- **Z (Lv 2): Water Jet** (8s) - Blast a high-pressure jet of water that pushes enemies away.  
- **H (Lv 4): Maelstrom** (45s) - A swirling whirlpool drags enemies in and batters them.  
```
Prismarine Crystals | Power Shard | Prismarine Crystals
Power Shard | Infused Core | Power Shard
Prismarine Crystals | Heart Of The Sea | Prismarine Crystals
```

**Sonic** - Speed and sound.  
- **R: Sonic Dash** (3s) - Break the sound barrier: a blazing fast dash that hits everything you pass.  
- **G: Shriek** (7s) - A deafening scream in front of you that hurts and throws enemies.  
- **Z (Lv 2): Pulse Wave** (10s) - Three pulses of sound ripple out from you.  
- **H (Lv 4): Resonance** (45s) - A field of shattering sound hurts every enemy inside it again and again.  
```
Amethyst Block | Power Shard | Amethyst Block
Power Shard | Infused Core | Power Shard
Amethyst Block | Bell | Amethyst Block
```


### Master (uses 2 Infused Cores) - 7 powers

**Inferno** - Living, roaring fire.  
- **R: Fireball Barrage** (5s) - Launch a volley of exploding fireballs.  
- **G: Flame Pillars** (12s) - Pillars of fire erupt under every enemy near you.  
- **Z (Lv 2): Fire Tornado** (15s) - A spinning tornado of flame rolls forward, burning everything.  
- **H (Lv 4): Hellfire** (45s) - Fireballs rain from the sky onto the area you aim at.  
```
Blaze Rod | Infused Core | Blaze Rod
Power Shard | Ghast Tear | Power Shard
Blaze Rod | Infused Core | Blaze Rod
```

**Tempest** - The storm obeys you.  
- **R: Call Lightning** (3s) - Bring a lightning bolt down where you aim.  
- **G: Thunderstorm** (20s) - Summon a storm that strikes every enemy around you.  
- **Z (Lv 2): Chain Lightning** (8s) - Lightning that jumps between up to six enemies.  
- **H (Lv 4): Eye of the Storm** (50s) - Stand in the eye of a storm: lightning strikes enemies near you every second.  
```
Lightning Rod | Infused Core | Lightning Rod
Power Shard | Trident | Power Shard
Lightning Rod | Infused Core | Lightning Rod
```

**Quake** - Shake the earth itself. Breaks blocks!  
- **R: Earthshatter** (6s) - A shockwave tears forward through the ground, launching enemies.  
- **G: Seismic Slam** (15s) - Leap up and crash down, blasting a crater around you.  
- **Z (Lv 2): Stone Spikes** (10s) - Spikes of rock erupt in a line, launching enemies.  
- **H (Lv 4): Tectonic Shift** (50s) - Rings of explosions ripple outward, shattering the ground around you.  
```
Tnt | Infused Core | Tnt
Power Shard | Anvil | Power Shard
Tnt | Infused Core | Tnt
```

**Excavator** - Tunnels and ores, instantly.  
- **R: Bore** (3s) - Drill a big tunnel where you look. Drops go into your inventory.  
- **G: Ore Blast** (15s) - Rip every ore near you out of the ground and into your inventory.  
- **Z (Lv 2): Vein Miner** (5s) - Mine the whole vein of the block you look at (up to 96 blocks), straight to your inventory.  
- **H (Lv 4): Quarry** (60s) - Dig out a huge pit under where you look, layer by layer. Everything goes to your inventory.  
```
Diamond Pickaxe | Infused Core | Diamond Pickaxe
Power Shard | Diamond Block | Power Shard
Diamond Pickaxe | Infused Core | Diamond Pickaxe
```

**Life Bloom** - Overflowing life force.  
- **R: Rejuvenate** (20s) - Fully heal, cleanse bad effects, fill hunger and gain extra hearts.  
- **G: Sanctuary** (30s) - Create a holy garden: heals you, burns monsters, grows crops.  
- **Z (Lv 2): Purify Pulse** (15s) - A wave of life: heals and cleanses you, and burns undead around you.  
- **H (Lv 4): Resurrection Garden** (60s) - A huge healing garden: big regeneration and protection, monsters inside wither away.  
```
Golden Apple | Infused Core | Golden Apple
Power Shard | Totem Of Undying | Power Shard
Golden Apple | Infused Core | Golden Apple
```

**Gravity** - Up and down are yours to decide.  
- **R: Gravity Well** (8s) - Lift every enemy into the air... then slam them down.  
- **G: Anti-Gravity** (15s) - Launch upward. Float, leap huge distances and never take fall damage.  
- **Z (Lv 2): Singularity Orb** (12s) - A slow orb that drags enemies toward it, then collapses.  
- **H (Lv 4): Zero-G** (50s) - Every enemy around you floats high into the air... and then falls.  
```
Shulker Shell | Infused Core | Shulker Shell
Power Shard | End Crystal | Power Shard
Shulker Shell | Infused Core | Shulker Shell
```

**Magma** - Molten rock from deep below.  
- **R: Magma Ball** (3s) - Lob a ball of molten rock that bursts into flame.  
- **G: Lava Geyser** (11s) - Geysers of lava erupt under every enemy near you.  
- **Z (Lv 2): Molten Armor** (30s) - Coat yourself in magma: fire proof, tougher, and you burn anything near you.  
- **H (Lv 4): Magma Field** (50s) - The ground around you turns to magma, and the air burns monsters.  
```
Magma Block | Infused Core | Magma Block
Power Shard | Lava Bucket | Power Shard
Magma Block | Infused Core | Magma Block
```


### Legendary (uses an Ascended Heart) - 8 powers

**Void Rift** - Tear a hole in reality. Very destructive!  
- **R: Black Hole** (30s) - Open a black hole that drags in mobs, items and blocks, then implodes.  
- **G: Void Step** (8s) - Phase through walls: teleport up to 48 blocks ahead.  
- **Z (Lv 2): Void Lance** (10s) - A lance of nothing that pierces through walls and every enemy in a line.  
- **H (Lv 4): Dimensional Collapse** (70s) - Three rifts tear open around your target, pulling everything in, then implode.  
```
Crying Obsidian | Ascended Heart | Crying Obsidian
Power Shard | Dragon Breath | Power Shard
Crying Obsidian | Power Shard | Crying Obsidian
```

**Solar** - The burning light of the sun. Melts blocks!  
- **R: Solar Beam** (25s) - Charge up, then fire a huge laser that follows your aim and melts through blocks.  
- **G: Sunflare** (20s) - A blinding flash: enemies are blinded and marked, undead burst into flames.  
- **Z (Lv 2): Sunspot** (15s) - A spot of blazing sunlight scorches everything inside it.  
- **H (Lv 4): Solar Barrage** (60s) - Beams of sunlight crash down from the sky on every enemy nearby.  
```
Gold Block | Ascended Heart | Gold Block
Power Shard | Beacon | Power Shard
Gold Block | Power Shard | Gold Block
```

**Phoenix** - Wings of fire and life after death.  
- **R: Wings of Fire** (45s) - Grow burning wings and fly freely for a while.  
- **G: Rebirth** (90s) - For a minute, if you would die you burst back to life in a fire nova.  
- **Z (Lv 2): Phoenix Dive** (12s) - Leap up and dive down in flames, exploding where you land.  
- **H (Lv 4): Firebird** (60s) - Release a giant firebird that hunts enemies and explodes on each one it hits.  
```
Blaze Rod | Ascended Heart | Blaze Rod
Power Shard | Elytra | Power Shard
Blaze Rod | Power Shard | Blaze Rod
```

**Chronos** - Master of time.  
- **R: Time Stop** (35s) - Freeze every enemy and arrow around you in time.  
- **G: Haste of Ages** (45s) - Move, mine and fight at unnatural speed.  
- **Z (Lv 2): Rewind** (20s) - Snap back to where you were 5 seconds ago, with the health you had then.  
- **H (Lv 4): Time Fracture** (70s) - Freeze every enemy nearby. When time restarts, all the damage hits at once.  
```
Clock | Ascended Heart | Clock
Power Shard | Recovery Compass | Power Shard
Clock | Power Shard | Clock
```

**Titan** - Grow into a giant.  
- **R: Titan Form** (60s) - Grow huge: more hearts, more damage, longer reach, climb blocks.  
- **G: Titan Stomp** (10s) - Stomp with crushing force. Much stronger in Titan Form.  
- **Z (Lv 2): Earth Grab** (12s) - Tear a boulder out of the ground and throw it.  
- **H (Lv 4): Colossus** (90s) - Grow into a true colossus: far bigger and stronger than Titan Form, crushing the ground as you walk.  
```
Iron Block | Ascended Heart | Iron Block
Power Shard | Heavy Core | Power Shard
Iron Block | Power Shard | Iron Block
```

**Venom** - Deadly toxins.  
- **R: Venom Spit** (2s) - Spit venom that poisons and withers its target.  
- **G: Toxic Cloud** (15s) - A thick poison cloud chokes every enemy inside.  
- **Z (Lv 2): Neurotoxin** (12s) - Toxin that jumps between enemies, paralysing them.  
- **H (Lv 4): Plague** (70s) - A plague spreads from you: every enemy nearby withers away, and it keeps spreading.  
```
Fermented Spider Eye | Ascended Heart | Fermented Spider Eye
Power Shard | Wither Rose | Power Shard
Fermented Spider Eye | Power Shard | Fermented Spider Eye
```

**Arcanist** - Pure arcane magic.  
- **R: Arcane Missiles** (3s) - Fire a burst of magic missiles that hunt down enemies.  
- **G: Mana Burst** (10s) - A burst of raw magic around you.  
- **Z (Lv 2): Arcane Orbs** (25s) - Magic orbs circle you and shoot at enemies.  
- **H (Lv 4): Arcane Cataclysm** (70s) - Arcane pillars crash down on every enemy around you.  
```
Enchanted Book | Ascended Heart | Enchanted Book
Power Shard | Enchanting Table | Power Shard
Enchanted Book | Power Shard | Enchanted Book
```

**Crimson** - Steal the life of your enemies.  
- **R: Life Lance** (3s) - A crimson lance that hurts its target and heals you.  
- **G: Crimson Nova** (12s) - A wave that drains every enemy around you to heal yourself.  
- **Z (Lv 2): Hemorrhage** (20s) - Every enemy nearby keeps losing health for a while.  
- **H (Lv 4): Blood Moon** (80s) - A red moon rises: you steal life from every monster around you and grow stronger.  
```
Redstone Block | Ascended Heart | Redstone Block
Power Shard | Totem Of Undying | Power Shard
Redstone Block | Power Shard | Redstone Block
```


### Mythic (uses a Cosmic Singularity + 2 Nether Stars) - 12 powers

**Supernova** - Become a dying star. Wipes out everything around you!  
- **R: Supernova** (30s) - Rise up, charge the power of a star and detonate. Enormous blast, you take no damage.  
- **G: Star Aegis** (20s) - A star-shield bubble: massive protection, orbiting stars fire beams and reflect arrows.  
- **Z (Lv 2): Solar Wind** (10s) - A storm of stellar fire blasts out in front of you.  
- **H (Lv 4): Hypernova** (60s) - Three stars ignite around your target and detonate one after another.  
```
End Crystal | Nether Star | End Crystal
Netherite Block | Cosmic Singularity | Netherite Block
End Crystal | Nether Star | End Crystal
```

**Cataclysm** - Rain fire from the sky. Wrecks the land!  
- **R: Meteor Storm** (25s) - Darken the sky and rain flaming meteors on your target, ending with one giant extinction meteor.  
- **G: Earth Rend** (12s) - Split the earth: a glowing fissure races forward, erupting in explosions and pillars of fire.  
- **Z (Lv 2): Volcano** (30s) - Raise an erupting volcano that spews lava bombs for several seconds.  
- **H (Lv 4): Apocalypse** (90s) - Meteors fall all around you while the ground splits open in every direction.  
```
Fire Charge | Nether Star | Fire Charge
Netherite Block | Cosmic Singularity | Netherite Block
Fire Charge | Nether Star | Fire Charge
```

**Ascendant** - Become a god. The only power with a **5th ability**!  
- **R: Ascension** (75s+) - A colossal pillar of light lifts you up and you burst into an angel: four golden wings, a double halo, flight and godlike strength for over a minute. The burst blasts monsters far away, and holy lances strike every monster near you each second.  
- **G: Judgment** (20s) - A giant holy sigil opens in the sky. Every monster in a gigantic area (128+ blocks, up to 200) is lifted up and frozen, struck one by one by pillars of light, then a final wave of light washes over the land. Kills drop Looting V loot at your feet.  
- **Z (Lv 2): Divine Aegis** (35s) - A huge golden dome surrounds you: 30 golden hearts that refill, monsters that touch it are burned and thrown back, and arrows and fireballs that enter it turn to light.  
- **H (Lv 4): Seraph's Wrath** (60s) - You rise into the air on six blazing wings and fire a colossal beam of holy light wherever you look. Everything in its path is burned and smitten, and the spot it hits erupts with golden blasts.  
- **X (Lv 5): Rapture** (90s) - The sky splits open above where you aim. After a warning, a gigantic pillar of light slams down and erases everything in a huge area: blocks, trees, hills and monsters, leaving a giant smoking crater. **Destroys blocks** (chests and other storage blocks are left alone).  
```
Totem Of Undying | Nether Star | Totem Of Undying
Beacon | Cosmic Singularity | Beacon
Totem Of Undying | Nether Star | Totem Of Undying
```

**Black Sun** - The light of a dead star.  
- **R: Eclipse Beam** (10s) - A beam of black sunlight that burns through blocks and withers enemies.  
- **G: Corona Burst** (15s) - The black sun's corona explodes out from you.  
- **Z (Lv 2): Eclipse** (45s) - A black sun rises over you: monsters nearby are weakened, marked and burned every second.  
- **H (Lv 4): Black Sun Collapse** (60s) - A dark star forms where you aim, swallows everything near it, then detonates.  
```
Crying Obsidian | Nether Star | Crying Obsidian
Netherite Block | Cosmic Singularity | Netherite Block
Crying Obsidian | Nether Star | Crying Obsidian
```

**Leviathan** - The fury of the deep ocean.  
- **R: Tidal Lance** (3s) - A lance of crushing water that pierces every enemy in a line.  
- **G: Maelstrom** (20s) - A colossal whirlpool drags enemies in and crushes them.  
- **Z (Lv 2): Tsunami** (25s) - A towering wall of water crashes forward over everything.  
- **H (Lv 4): Wrath of the Deep** (70s) - Pillars of seawater and lightning erupt under every enemy for miles.  
```
Heart Of The Sea | Nether Star | Heart Of The Sea
Conduit | Cosmic Singularity | Conduit
Heart Of The Sea | Nether Star | Heart Of The Sea
```

**Stormlord** - Command thunder like a god.  
- **R: Thunder Hammer** (4s) - Hurl a hammer of lightning. It strikes where it lands and chains to more enemies.  
- **G: Storm Cage** (20s) - A cage of lightning: anything inside is shocked over and over.  
- **Z (Lv 2): Thunderclap Leap** (15s) - Leap high and crash down in a storm of lightning.  
- **H (Lv 4): Ragnarok** (80s) - The sky turns black and lightning hammers every enemy around you for a long time.  
```
Lightning Rod | Nether Star | Lightning Rod
Mace | Cosmic Singularity | Mace
Lightning Rod | Nether Star | Lightning Rod
```

**Dragonheart** - The heart and fire of a dragon.  
- **R: Dragon Breath** (8s) - Breathe a torrent of dragonfire that melts anything in front of you.  
- **G: Wing Gust** (12s) - Beat mighty wings: a storm of wind hurls everything away.  
- **Z (Lv 2): Dragon Scales** (45s) - Grow dragon scales: huge protection, fire proof, and nearby enemies burn.  
- **H (Lv 4): Dragon Form** (80s) - Become a dragon: fly on burning wings and rain fireballs on every enemy below.  
```
Dragon Breath | Nether Star | Dragon Breath
Dragon Head | Cosmic Singularity | Dragon Head
Dragon Breath | Nether Star | Dragon Breath
```

**Absolute Zero** - The coldest cold there is.  
- **R: Glacial Spike** (4s) - Giant spikes of ice tear through the ground in a line.  
- **G: Ice Prison** (20s) - Lock every enemy near you inside a block of ice, then shatter it.  
- **Z (Lv 2): Blizzard** (35s) - A huge blizzard: enemies in it freeze, slow down and take damage.  
- **H (Lv 4): Absolute Zero** (80s) - Everything around you freezes solid: water, ground and monsters. Then the monsters shatter.  
```
Blue Ice | Nether Star | Blue Ice
Netherite Block | Cosmic Singularity | Netherite Block
Blue Ice | Nether Star | Blue Ice
```

**Nebula** - The power of the cosmos.  
- **R: Starfall** (6s) - Stars fall from the sky onto the spot you aim at.  
- **G: Gravity Lens** (15s) - Bend space: enemies are dragged into a glowing nebula and crushed.  
- **Z (Lv 2): Wormhole** (15s) - Open a wormhole and step out far away (up to 80 blocks), blasting enemies at the exit.  
- **H (Lv 4): Big Bang** (90s) - Pull every enemy around you into one point... then a new universe explodes out of it.  
```
End Crystal | Nether Star | End Crystal
Beacon | Cosmic Singularity | Beacon
End Crystal | Nether Star | End Crystal
```

**Reaper** - Harvest the souls of your enemies.  
- **R: Soul Scythe** (3s) - A huge sweep of the scythe cuts everything in front of you and feeds you their life.  
- **G: Soul Siphon** (12s) - Rip the souls out of every enemy nearby to heal yourself.  
- **Z (Lv 2): Wraith Form** (45s) - Become a wraith: invisible, fast and deadly. Monsters lose track of you.  
- **H (Lv 4): Death's Door** (70s) - Every enemy around you that is below half health dies instantly. The rest are badly hurt.  
```
Wither Skeleton Skull | Nether Star | Wither Skeleton Skull
Netherite Block | Cosmic Singularity | Netherite Block
Wither Skeleton Skull | Nether Star | Wither Skeleton Skull
```

**Genesis** - The power that grows worlds.  
- **R: Thorn Eruption** (4s) - Giant thorned roots burst out of the ground in a line.  
- **G: Verdant Surge** (20s) - Life surges through you: full heal, cleanse and strong regeneration.  
- **Z (Lv 2): Rooting Vines** (20s) - Vines trap every enemy in an area so they can't move, and poison them.  
- **H (Lv 4): World Tree** (90s) - Grow a giant tree where you aim. Its roots impale every enemy around it.  
```
Spore Blossom | Nether Star | Spore Blossom
Totem Of Undying | Cosmic Singularity | Totem Of Undying
Spore Blossom | Nether Star | Spore Blossom
```

**Reality Warper** - Rewrite the rules of the world.  
- **R: Reality Slash** (4s) - Cut reality itself: a long slash that hits everything along it.  
- **G: Glitch Step** (10s) - Glitch through space behind three enemies, striking each.  
- **Z (Lv 2): Distortion Field** (30s) - Inside this field, gravity and direction go crazy for monsters.  
- **H (Lv 4): Erase** (90s) - Reality forgets every monster around you. Bosses still take a massive hit.  
```
Echo Shard | Nether Star | Echo Shard
Heavy Core | Cosmic Singularity | Heavy Core
Echo Shard | Nether Star | Echo Shard
```

## Effects and sounds

Mythic powers use real 3D effects instead of only particles: glowing flares, expanding shockwave rings, pillars of light, lightning bolts, golden wings and a halo, and flaming rock meteors that tumble out of the sky. They also have their own sounds (supernova blast, meteor whoosh and impact, earth splitting, holy choir). It's all built into the mod, so you don't need a separate resource pack. Your own Mythic explosions, fire and lightning can't hurt you.

## Commands

* `/powers list` - see your powers and levels.
* With cheats on: `/powers grant <power> [level]`, `/powers mastery <power> <0-50>`, `/powers reset`, `/powers nocooldown` (great for trying every power).

## Notes

* Destructive powers (Quake, Void Rift, Solar, Supernova, Cataclysm, Inferno) **break blocks**. They never touch chests or other blocks with storage, or bedrock.
* Area attacks only hit **monsters** (and mobs attacking you). Your tamed pets and villagers are safe.
* Excavator drops go straight into your inventory and use your held tool's Fortune / Silk Touch.

## Building it yourself

Push this folder to GitHub: the included workflow (`.github/workflows/build.yml`) builds the jar automatically. Download it from the run's **Artifacts**. Or run `gradle build` with Java 21; the jar ends up in `build/libs/`.
