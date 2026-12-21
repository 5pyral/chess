# Chess

Native Android chess for Seamus. Overhead board, legal chess rules, computer opponents from Rookie to Grandmaster, board and piece styles, local login, saved games, two-player online play, holiday screens, bot portraits, and original coaches.

The Gotham bot is an original attacking, commentary-style opponent inspired by chess-stream entertainment. It is not affiliated with GothamChess and does not use that brand's likeness or logos.

Night Technique is an original board and piece theme inspired by a dark sorcery mood. It does not copy Jujutsu Kaisen characters, logos, or artwork.

## Install the APK

1. Download `chess.apk` from the latest GitHub Release for this repository.
2. On the phone, allow installs from the browser or Files app if Android asks.
3. Open the APK and install. The build is signed with the debug key so it can be sideloaded.
4. Requires Android 8.0 (API 26) or newer.

From a computer with USB debugging:

```bash
adb install chess.apk
```

## Play

1. From Home, tap a bot or coach to play, continue a saved game, or choose pass and play or online play.
2. You play White against the computer or a coach. Tap a piece, then tap a highlighted square.
3. Use the slider to set the bot from Rookie to Grandmaster. Named bots jump the slider to Rookie, Club Player, Gotham, Master, or Grandmaster. King James sits above that slider: level 120, search depth 7, and 4.8 seconds a move, with no random or slack moves. Grandmaster is level 100, depth 5, and 3 seconds. Each named bot has a picture and a short strength label. King James uses an original anime portrait.
4. If you lose a computer game or a coach game by checkmate or resignation, the loss review analyzes every move from both sides.

## Holiday screens

The in-app colors, title, and greeting follow the calendar, using the same dates as the launcher icon. December uses the Christmas Chess theme. Other seasons are New Year on January 1, Valentine on February 14, St. Patrick on March 17, Halloween in October, Thanksgiving week in November, and the default chess look on other days. Each season paints a moving backdrop, glowing cards, and an Elo ring on the home and stats screens.

The game screen keeps the board large on a phone. Opponent status, captures, coach chips, and moves sit in a compact strip under the board so a tap still lands on a square.

Captures follow normal chess. The capturing piece takes the other piece immediately.

## Coaches

Coaches are Mira Calder (openings), Otto Brindle (tactics), Sable Quinn (endgames), Nia Voss (attack), Bram Ellison (defense), Lumen Hart (combinations), King James (practical play), and Gotham (attack). King James is also a computer bot and the strongest coach: play level 120, hint search depth 7, and live-review depth 6. The other coaches play at levels 48 to 70 and search hints at depth 3. Both King James portraits use the same original anime drawing. Each coach shows a short strength label and no biography. Gotham remains the original fictional rook character and is still available as a computer bot. Gotham is not affiliated with GothamChess and does not use that brand's likeness.

As a bot, Gotham plays from the computer list with attacking commentary. As a coach, Gotham can be called for a hint in any game except online play, and can be played with a live review after each of your moves. When you play Gotham as a coach, it still uses the attacking Gotham play style.

Call coach is available in computer, coach, and pass-and-play games. It is hidden in online play. The chosen coach's picture appears with the hint, the suggested legal move, and highlights on the from and to squares.

Play a coach starts a game against the selected coach. After each of your moves, that coach gives a live review: perfect, well, inaccuracy, mistake, or blunder, then replies.

While a game with a coach is active, the board splits in half. Your half keeps the board and piece style you chose. The other half uses that coach's board. A piece switches to that coach's full original design only while it stands on the coach's half. An animated effect also plays behind the board, and each coach has a different one. The board stays solid so the squares stay readable. This happens in play-coach games and when you call a coach in a computer or pass-and-play game. Choosing another coach after that switches the look again. Online games keep the board and pieces you picked.

- Mira Calder: Dawn rays
- Otto Brindle: Spark storm
- Sable Quinn: Silver mist
- Nia Voss: Hearth fire
- Bram Ellison: Keep dust
- Lumen Hart: Prism beams
- King James: Crown light
- Gotham: Black flames

- Mira Calder: First Light board, Dawn pieces
- Otto Brindle: Crossfire board, Spark pieces
- Sable Quinn: Long Quiet board, Crescent pieces
- Nia Voss: Red Current board, Rush pieces
- Bram Ellison: Stonekeep board, Shield pieces
- Lumen Hart: Prism Court board, Facet pieces
- King James: Crown Ink board, Ink crown pieces
- Gotham: Rook Lantern board, Rook eye pieces

King James pieces are a royal set with gold crowns. Gotham pieces are the original fictional rook, with glowing orange slit eyes like the Gotham coach portrait. These looks use original names and drawings. They do not use Domain Expansion, Jujutsu Kaisen names, characters, outfits, or other copyrighted looks. King James stays the strongest bot and coach.

Coach portraits use a shared linocut print style, except King James, who uses the original anime portrait. The King James bot uses that same portrait. Gotham as a bot still uses the original rook portrait. Gotham as a coach uses a matching linocut rook portrait.

## Elo

Each player starts at 800 Elo. After a rated game, Elo changes by K × (score − expected score). Score is 1 for a win, 0.5 for a draw, and 0 for a loss. Expected score is 1 / (1 + 10^((opponent − player) / 400)). K is 32 for the first 30 games and 16 after that. Bot and coach opponents are rated 400 + 18 × level. Grandmaster is 2200. King James is 2560. Online opponents are rated 1200. Pass and play does not change Elo. Logged-in Elo is saved with stats. Guest Elo is saved on the device.

## Customization

Board styles: Classic felt, Walnut, Ice, Midnight, Night Technique, plus each coach's board: First Light, Crossfire, Long Quiet, Red Current, Stonekeep, Prism Court, Crown Ink, and Rook Lantern.

Piece styles: Classic 2D, Sculpted 3D, Invisible, Letters, Neon outline, Night seals, plus each coach's pieces: Dawn, Spark, Crescent, Rush, Shield, Facet, Ink crown, and Rook eye.

Invisible pieces hide the artwork. Last-move squares, check, and legal-move marks stay visible so the game can still be played.

The launcher icon changes by date. December uses the Christmas icon. Other dates use New Year, Valentine, St. Patrick, Halloween, Thanksgiving week, or the default chess icon. Android applies the change the next time the app starts.

## Login, saved games, and stats

Create an account or log in on the device. Usernames and password hashes stay in local storage. There is no remote login server.

After login, finished games update that player's stats: games, wins, losses, draws, bot wins, online results, the strongest bot beaten, and Elo. Guest games can still be saved, and guest Elo is kept on the device, but the full stats screen asks you to log in.

Every game saves after each move and can be resumed from Saved games after the app is closed.

## Online play

LAN play works with no extra server. Both phones must be on the same Wi-Fi.

1. One player taps Host LAN game and shares the shown IP address.
2. The other player enters that IP and taps Join LAN game.
3. The host plays White. Moves are sent as chess UCI text on port 47321.

Internet rooms need `server/relay.py` running on a machine both players can reach. This repository includes that relay, but the release does not host it. Enter the relay host, port 47474, and a shared room code.

## Build from the command line

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew testDebugUnitTest assembleRelease
```

The release APK is `app/build/outputs/apk/release/app-release.apk`.
