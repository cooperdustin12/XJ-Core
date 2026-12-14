# Campfire Sessions

Open Offline music on the map or Music → Offline. Select a song to start in album order. Shuffle play starts a shuffled queue. Repeat all wraps the queue. Pause retains position in the running process. The player shares audio focus and a playback service with internet music.

The ten Josh Woodward recordings come from Jamendo releases preserved by Internet Archive. See Credits inside the player for individual links. Music by Josh Woodward (https://www.joshwoodward.com), Creative Commons Attribution 3.0 Unported (https://creativecommons.org/licenses/by/3.0/). Audio is copied without re-encoding. Embedded images are omitted and source tags added. The landscape illustrations are generated in the player.

From android with Python 3, Mutagen and FFmpeg including ffprobe, run

```sh
python3 tools/campfire.py
python3 checks/campfire.py
```

The downloader checks SHA-256 against app/src/main/assets/songs.psv. A directory of previously downloaded MP3s with their original names can be supplied as the first argument. Build with the usual map and international music assets. Pass the APK path to checks/campfire.py to verify packaged tracks and optionally pass the original download directory second for a decoded audio comparison.

## Device check

Start in airplane mode with Wi-Fi off. Play Follow the Road, seek, pause, resume, lock the screen and verify the next track starts. Check shuffle, repeat and headset disconnect. Restore connectivity, start an internet station and switch back to Campfire. Confirm only one source plays and local tracks stay out of station history.
