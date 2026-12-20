# Chess

Native Android chess for Seamus. Overhead board, legal chess rules, computer opponents from Rookie to Grandmaster, board and piece styles, local login, saved games, and two-player online play.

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

1. From Home, play the computer, pass and play, or start online play.
2. You play White against the computer. Tap a piece, then tap a highlighted square.
3. Use the slider to set the bot from Rookie to Grandmaster. Named bots jump the slider to Rookie, Club Player, Gotham, Master, or Grandmaster.
4. If you lose a computer game by checkmate or resignation, the loss review analyzes every move you played.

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
