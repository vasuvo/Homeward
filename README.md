# Homeward

Small Paper 26.3 plugin for the ATDisc server.

- `/home`: teleports you to your bed or respawn anchor (the spot you'd respawn at). If you have none,
  or it's broken, blocked or out of charge, you're told so and nothing happens.
- `/spawn`: teleports you to the spawn of the server's respawn world.

Both wait `warmup-seconds` (3) first, with a countdown in the action bar. Moving more than
`move-tolerance` (0.5) blocks, or taking any damage, cancels the teleport; looking around doesn't.
Dying or leaving also cancels it. Only one countdown per player at a time.

Permissions `homeward.home` and `homeward.spawn` are given to everyone by default.

On ATDisc these replace modern-essentials' `home`, `sethome`, `delhome` and `spawn` commands, which are
turned off in `plugins/modern-essentials/config.yml` → `commands.disabled`.

## Build

`./gradlew build` (runs the tests), jar in `build/libs/`. `./gradlew runServer` starts a local Paper
26.3 test server with the plugin installed.
