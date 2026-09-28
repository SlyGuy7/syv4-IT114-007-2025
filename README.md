# RPS Arena

Multiplayer Rock-Paper-Scissors over the network, where the last player standing wins. It's a Java client/server game with a Swing desktop client, built as my IT-114 final project at NJIT (Fall 2025).

![A round in progress with RPS-5 unlocked](docs/screenshots/round.png)

<table>
  <tr>
    <td><img src="docs/screenshots/lobby.png" alt="Lobby with open rooms and chat"></td>
    <td><img src="docs/screenshots/ready.png" alt="Ready-up screen with the RPS-5 host setting"></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/game-over.png" alt="Final standings after a game"></td>
    <td><img src="docs/screenshots/light-mode.png" alt="Light mode"></td>
  </tr>
</table>

## How the game works

- **Rooms:** players meet in the lobby, then create or join a game room with its own chat.
- **Starting:** everyone presses **Ready**. The game starts when every player in the room (2 or more) is ready.
- **Seating:** players are seated in a random circle. Each round, everyone picks a move before the 30-second timer runs out.
- **Attacks:** each player attacks the next player clockwise (A → B, B → C, C → A). If your move beats theirs, they're knocked out and you score a point. Elimination happens on defense.
- **Forfeits:** players who don't pick in time forfeit.
- **Standoffs:** if a round would knock out everyone (for example Rock → Scissors → Paper around a circle of three), nobody is eliminated.
- **Winning:** the last player standing wins. After 15 rounds, the survivor with the most points wins.
- **RPS-5:** a host setting that adds Lizard and Spock once three or fewer players remain.

## Run it

You need **Java 22 or newer** (Java 25 LTS recommended). The Gradle wrapper downloads everything else.

```bash
./gradlew server          # start a server on port 3000   (-Pport=4000 for another port)
./gradlew client          # open a game window; run it again for each player
```

On Windows use `gradlew.bat` instead of `./gradlew`. To play with friends on other machines, they enter your computer's IP address on the sign-in screen, and port 3000 must be reachable.

### Runnable jar

```bash
./gradlew jar
java -jar build/libs/rps-arena.jar            # game window
java -jar build/libs/rps-arena.jar server     # server (optional port: ... server 4000)
```

Each push to GitHub builds the jar, and you can download it from the workflow run's **Artifacts**.

## Tests

```bash
./gradlew build
```

This compiles the game and every homework module, runs the tests, and builds the jar. The tests cover:

- **`MoveTest`:** every Rock-Paper-Scissors-Lizard-Spock matchup, how wins are described, and input parsing.
- **`RoundResolverTest`:** the round rules, including clockwise attacks, elimination on defense, forfeits, standoffs and RPS-5 moves.
- **`GameFlowTest`:** starts a real server and plays whole games over sockets with scripted players. It covers host-only settings, invalid and duplicate moves, knockouts, the round timer, and announcing the winner.

GitHub Actions runs the same build on every push.

## Project layout

```
Project/            RPS Arena (packages match folder names: Project.Server, Project.Client, ...)
  Server/           Server, rooms, GameRoom (game flow) and RoundResolver (pure round rules)
  Client/           Client networking singleton, ClientUI window, Theme, Views/
  Common/           Payloads shared by client and server, Move (the rules of each hand)
  Launcher.java     Entry point for the jar
tests/              JUnit tests
M2/ ... M5/         Weekly homework modules (compiled on every build)
NDFF/               Course reference project, a card game on the same framework (kept as-is)
Project/*.pdf       Milestone submissions; see Project/proposal.md
```

Under the hood:
- **Networking:** Java sockets with serialized `Payload` objects, and one `ServerThread` per client.
- **Timers:** round timers use `TimedEvent`.
- **UI:** the client uses the [FlatLaf](https://www.formdev.com/flatlaf/) look and feel, with dark and light themes (View → Dark mode). It falls back to the system look and feel when FlatLaf isn't on the classpath, so the course's `build.sh`/`run.sh` scripts still work.

## Credits

Steven Vernikov · IT-114-007, Fall 2025 · [Demo video](https://www.youtube.com/watch?v=t9dAvGbHrQI)

The networking framework (rooms, payloads, `BaseGameRoom`) started from the course's milestone baseline code. Move icons use the system emoji font.
