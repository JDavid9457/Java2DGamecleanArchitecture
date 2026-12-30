# Java 2D Game Project (Work in Progress)

This repository contains a Java 2D game project that I've been working on, inspired by a tutorial from Ryisnow on YouTube. Please note that this project is a work in progress, and I'm sharing it to keep my GitHub account active and to potentially inspire others who are interested in game development.

## Project Overview

This Java 2D game project is aimed at helping me learn game development using Java. I followed along with the tutorial by Ryisnow to create this game. While the code is not yet finished, I've decided to share it here as a way to track my progress and share what I've learned.

## What the Game Does Today

![Hacking a robot by guessing its password](docs/hacking.png)

**World**

- A big outdoor map with a small village: the merchant's house and three more to go into, with neighbours who give advice, stroll by day and sleep at home at night.
- The armory of the village, where Vera sells weapons and improves them for money: a shotgun, hollow point, fire, blast and shock bullets (X changes them) and weapon kits.
- Liquor (staggering, seeing double and, after too much, throwing up), cigarettes, and mushrooms that make the player see things. Empty bottles are kept to throw, or sold for half their price.
- An old pickup truck to repair: its wheels, engine and fuel are scattered about the world, a robot can look for them and carry them, and it helps with the repair. Then it can be driven, running over enemies: it picks up speed, slows down on the bends and rolls on when the keys are let go.
- A grown-up, detailed main character: eight-step walk, a standing pose and its own pictures with every weapon, from the four sides.
- Villagers, soldiers, bandits, zombies and robots drawn like the main character: with volume, eight steps and their own clothes.
- Shadows that go round with the sun: long in the morning and in the evening, short at noon, faint when it rains.
- Wind that bends the trees: now and then from noon to the evening, never late at night, and always when it rains.
- Animals: hens that lay eggs in the village, deer that run as soon as they see you, and a pack of wolves that howl to call each other. They leave meat, eggs and pelts, to eat or to sell.
- A fenced town by the lake, southwest of the village: no zombie, robot nor any other monster goes in or comes near its railings, except the robots you have hacked, which go in with you. A guard, a farmer and her daughter live there with a dog, a cat, cows, sheep and hens that answer when you speak to them.
- The first act of the story: an opening scene (your plane is shot down, Esc skips it), and you wake up in Don Rogelio's refuge with three hearts and nothing else. Their favours pay with a sword, an axe, a pickaxe and a phone, and lead to the switched-off data center. The current goal is shown at the top and marked on the minimap.
- The town's laboratory: two labs, a room full of servers and VEGA, an artificial intelligence that was switched off years ago.
- Hunger: breakfast is at 7, lunch at 12 and dinner at 19. Eating anything takes it away; after three hours without food you walk slower and lose half a heart every hour, but you do not die of it.
- The town's restaurant, where Doña Berta sells arepas, empanadas, stew and juice.
- An abandoned hospital west of the north road: only the medical robots are left, around it and inside.
- An army base half destroyed in the southeast forest, guarded by the military robots.
- A gold mine north of the village: always dark, with veins of gold, silver and rubies to break with the pickaxe and sell. An allied robot told to work digs there and brings what it finds.
- An errand: the old man wants the book he lost in the ruins.
- Crafting in the workshop: Bruno makes molotovs, grenades, tools and clothes out of bottles, stones, wood, pelts and ore; Efraín, the mechanic, repairs your robots and makes batteries, shock rounds, weapon kits and even a laser gun.
- Grenades and explosive rounds bring down the trees around.
- A clock: a whole day lasts 24 real minutes, the nights are dark and it rains from time to time.
- Trees and rocks break with the right tool, and the water can be swum (without weapons).
- A round map in the corner: it is drawn as you walk, or as a robot explores for you. Red dots are enemies, green ones your robots, white ones people, yellow ones things to pick up and light blue ones computers.
- Saving in three slots at the old computer, or at the ones inside the houses, each with its picture.

**Fighting**

- Sword, axe, pickaxe, chainsaw (it overheats), pistol, machine gun and laser gun, plus stones and empty bottles to throw.
- Grenades that roll, beep and blow up, and molotov cocktails that leave the ground burning for five seconds. Both can hurt you, but not your own robots. The merchant sells them, and soldiers and bandits sometimes drop them.
- A shield that blocks and, raised at the right moment, parries.
- A bulletproof vest that stops 10 shots or thrown things before it is torn apart. It does not stop bites nor blows.
- Silent boots: soldiers and robots notice you from half as far.

**Enemies**

- Zombies lose the arms, the legs or the head, and may get back up. They fear the flashlight.
- Soldiers shoot, bandits steal your money and run away, robots hunt with a laser, and there are slimes too.
- Robots of several models, each with its own attack, always announced: the war robot fires a volley, the two missile tanks fire one or two missiles that blow up, the sapper strikes with its claws, the forklift charges and is knocked out if it crashes, the drone calls the others and the medical one mends its side.
- Enemies hear shots, but not those of a silenced weapon.
- A fallen soldier drops the gun they carried, and you can take it.

**Hacking robots**

- With a phone, come up to a robot from behind and press H. There are six ways in; A and D choose one:
  - **Password**: the terminal of the robot fills the screen, with eight words lost among signs. A wrong one tells how many of its letters are in their place, and the signs between `<` and `>` take away a wrong word.
  - **Signal**: stop three moving pieces in the middle.
  - **Electronic pulse**: tune the frequency and the amplitude of your signal until it is like the target, and lock it. Five signals in a minute; the fifth mistake is the last one.
  - **Commands**: enter six directions in order.
  - **Circuits**: turn the pieces so the power gets to the core, in 18 turns.
  - **Vulnerabilities**: find the three weak nodes and avoid the firewalls. A number tells how many weak ones there are around.
- In the others, two mistakes are forgiven. Failing raises the alarm and locks the phone for a while.
- Each model has a weak spot: one of the six ways forgives one more mistake.
- A hacked robot (its eyes and chest light go from red to green) is yours until it breaks: it goes through doors with you and is saved with the game. Zombies ignore it. It protects you, attacks, goes where you say, explores the map on its own, gets repaired, shuts down or blows up on an enemy.

**Inventory and shop**

- The workshop (X in the inventory) improves a weapon with kits: damage, power (how far it pushes), rate and, for guns, reach; it also changes the kind of bullets and fits a silencer.
- Things can be dropped with G and picked up again.
- Alike items share one slot, with their number. The merchant buys and sells.
- A red potion fills 3 hearts, a medkit fills them all, and a blue potion makes you run twice as fast.

### Controls

| Key | What it does |
|---|---|
| W A S D | Move |
| Enter | Attack, talk, use, confirm |
| Space | Raise the shield |
| F | Fireball (uses mana) |
| G / B | Throw a stone / an empty bottle |
| E / Q | Throw a grenade / a molotov cocktail |
| H | Take out the phone |
| C | Character and inventory |
| X | Change the kind of bullets; in the inventory, the weapon workshop |
| P | Pause |
| Esc | Options; in the inventory, close it |

For testing: T moves the clock on, Y starts or stops the rain and R loads the map again.

## Getting Started

To run this game on your local machine, you will need:

1. **Java Development Kit (JDK)**: Version 26 or later. You can download it from [Oracle](https://www.oracle.com/java/technologies/javase-downloads.html) or use an open-source alternative like OpenJDK.

2. **Integrated Development Environment (IDE)**: You can use any Java-compatible IDE, such as Eclipse, IntelliJ IDEA, or Visual Studio Code.

3. **Clone the Repository**: Use the following command to clone this repository to your local machine:

   ```bash
   git clone https://github.com/JDavid9457/Java2DGamecleanArchitecture.git
   ```

4. **Open the Project**: Open the project in your chosen IDE.

5. **Run the Game**: run `applications.app.Main` from your IDE. From a terminal, run `mvn package` and then start that class with `target/classes` and the Gson library in the classpath. `mvn test` runs the tests, including the architecture rules. Please note that since this is a work in progress, there may be incomplete or buggy features.

## Architecture

The code follows a clean architecture with the package layout of the Bancolombia scaffold. Dependencies only point inwards, and `ArchitectureTest` (ArchUnit) fails the build if one points the wrong way.

```
applications/app                  Main, the window and the composition root (builds and connects everything)
infrastructure/entrypoints        what drives the game: keyboard (KeyHandler) and the game loop
infrastructure/drivenadapters     what the game drives: audio, settings file, map files, rendering, screens
domain/usecase                    the game logic, every class ending in UseCase: world, entities, items, input per screen, trade
domain/model                      values and rules with no dependencies: character, geometry, game, rules
  <package>/gateway               the interfaces of each package: its ports (AudioPort, MapLoader...) and its contracts
  exceptions                      BusinessException (B001...) and TechnicalException (T001...)
```

## Issues and Feedback

If you encounter any issues while running the game or have suggestions for improvement, please open an issue on this repository. Your feedback is valuable, and it may help me enhance the project.

## Acknowledgments

I want to express my gratitude to Ryisnow for creating the tutorial that inspired this project. Learning from others' work is a valuable way to grow as a developer, and I hope this project can inspire others in the same way.

Thank you for visiting my GitHub repository, and I hope you find this project interesting!
