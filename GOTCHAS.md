# Gotchas

## Linux: only this app is very quiet, other apps are fine
- Cause: PipeWire saved a very low stream volume (`volume` 0.0156) for the app. What set it is unknown.
- `wpctl set-volume` does not fix it (it changes only `channelVolumes`).
- Fix, while a song plays:
  1. `wpctl status` and note the id of `PipeWire ALSA [ytm-rs]` under Streams.
  2. `pw-cli set-param <id> Props '{ volume: 1.0 }'`
- WirePlumber saves it, so it stays after a restart.

## Loud songs crackle or sound harsh
- Volume normalization was off and the system volume was above 100%.
- Fix: Settings, Normalization, Loud (or Normal).
