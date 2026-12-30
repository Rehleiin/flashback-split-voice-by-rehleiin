# Flashback Split Audio

Your friend screams "CREEPER!" at full volume, right over the perfect sound of a waterfall – and in your Flashback export, both are baked together forever. Want to turn the screaming down? Too bad. Want to cut your own mumbling? Also too bad.

**Flashback Split Audio** fixes that: when you export a replay, the Simple Voice Chat voices land in their own audio files next to the video – just like separate tracks in OBS.

## What you get
Next to `my-video.mp4`:
- `my-video_voice_me.wav` – only your voice
- `my-video_voice_others.wav` – everyone else
- `my-video_music.wav` – music (optional)
- `my-video_ambience.wav` – weather and ambient sounds (optional)

Drop them into CapCut, DaVinci Resolve, Premiere or any other editor at 0:00 – they start and end exactly with the video.

## Features
- Your voice and everyone else's on separate tracks (or all in one, if you prefer)
- Voices are removed from the video automatically, so you don't get them twice
- Full volume, no distance fade – perfect for mixing
- **Optional: directional voices** – other players get quieter with distance and come from the left or right, as heard from each clip's camera (your own voice always stays centered and full)
- **Optional: music track** – game music, music discs and audio files from Flashback's timeline
- **Optional: ambience track** – weather, cave and biome sounds, water, fire, lava and the AmbientSounds mod
- Settings via Mod Menu (English & German)

## Settings (Mod Menu)
| Option | Default |
|---|---|
| Export voice tracks | On |
| Own voice on its own track | On |
| Remove voice from video | On |
| Directional voices (others) | Off |
| Music on its own track | Off |
| Ambience on its own track | Off |
| Remove music & ambience from video | On |

Stored in `config/flashback-split-audio.properties`.

## How to use
1. Record with Flashback and Simple Voice Chat as usual
2. In the export window, tick **Record Audio**
3. Export – the WAV files appear next to the video

## Good to know about music
- Flashback does not record which songs were playing. Minecraft picks new ones during the export, at its usual long intervals. For continuous music, set **Options > Music & Sounds > Music Frequency** to Constant before you export.
- If your music slider is at 0, the music track still gets music at full volume, as long as music is removed from the video.
- A track without any sound is not saved.

## Requirements
- Minecraft 26.4, Fabric Loader 0.20+
- [Flashback](https://modrinth.com/mod/flashback)
- [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) (only needed for the voice tracks)
- Optional: Mod Menu

## License
MIT
