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

1. From Home, play the computer, play a coach, pass and play, or start online play.
2. You play White against the computer or a coach. Tap a piece, then tap a highlighted square.
3. Use the slider to set the bot from Rookie to Grandmaster. Named bots jump the slider to Rookie, Club Player, Gotham, Master, or Grandmaster. Each named bot has a picture.
4. If you lose a computer game or a coach game by checkmate or resignation, the loss review analyzes every move you played.

## Holiday screens

The in-app colors, title, and greeting follow the calendar, using the same dates as the launcher icon. December uses the Christmas Chess theme. Other seasons are New Year on January 1, Valentine on February 14, St. Patrick on March 17, Halloween in October, Thanksgiving week in November, and the default chess look on other days.

## Coaches

Coaches are original characters with original portraits: Mira Calder (openings), Otto Brindle (tactics), Sable Quinn (endgames), Nia Voss (attack), Bram Ellison (defense), Lumen Hart (combinations, anime-style), and Gotham (attack). Gotham remains the original fictional rook character and is still available as a computer bot. Gotham is not affiliated with GothamChess and does not use that brand's likeness.

As a bot, Gotham plays from the computer list with attacking commentary. As a coach, Gotham can be called for a hint in any game except online play, and can be played with a live review after each of your moves. When you play Gotham as a coach, it still uses the attacking Gotham play style.

Call coach is available in computer, coach, and pass-and-play games. It is hidden in online play. The chosen coach suggests a legal move, highlights the from and to squares, and explains the idea.

Play a coach starts a game against the selected coach. After each of your moves, that coach gives a live review: perfect, well, inaccuracy, mistake, or blunder, then replies.

## Customization

Board styles: Classic felt, Walnut, Ice, Midnight, Night Technique.

Piece styles: Classic 2D, Sculpted 3D, Invisible, Letters, Neon outline, Night seals.

Invisible pieces hide the artwork. Last-move squares, check, and legal-move marks stay visible so the game can still be played.

The launcher icon changes by date. December uses the Christmas icon. Other dates use New Year, Valentine, St. Patrick, Halloween, Thanksgiving week, or the default chess icon. Android applies the change the next time the app starts.

## Login, saved games, and stats

Create an account or log in on the device. Usernames and password hashes stay in local storage. There is no remote login server.

After login, finished games update that player's stats: games, wins, losses, draws, bot wins, online results, and the strongest bot beaten. Guest games can still be saved, but the stats screen asks you to log in.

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
