# Chess

Native Android chess for Seamus. Overhead 2D board, legal chess rules, and a computer opponent whose strength runs from Rookie to Grandmaster.

The Gotham bot is an original attacking, commentary-style opponent inspired by chess-stream entertainment. It is not affiliated with GothamChess and does not use that brand's likeness or logos.

## Install the APK

1. Download `chess.apk` from the GitHub Release for this repository.
2. On the phone, allow installs from the browser or Files app if Android asks.
3. Open the APK and install. The build is signed with the debug key so it can be sideloaded.
4. Requires Android 8.0 (API 26) or newer.

From a computer with USB debugging:

```bash
adb install chess.apk
```

## Play

1. You play White. Tap a piece, then tap a highlighted square.
2. Use the slider to set the bot from Rookie to Grandmaster. Strength, search depth, and thinking time all rise across that range.
3. Named bots jump the slider to a set level: Rookie, Club Player, Gotham, Master, Grandmaster.
4. Promotion asks for a piece. Castling and en passant are legal when the rules allow them.
5. If you lose by checkmate or resignation, the app analyzes every move you played and shows how the game could have been won, what to do better, what was played well, and what was played perfectly.

## Build from the command line

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`.
