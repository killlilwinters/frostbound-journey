# Moblab maintenance

Read [README.md](README.md) for the scene format and MCP examples. The renderer uses JDK 25 and Python 3.13. No Gradle build or game launch is needed.

For player changes, compare the local version's HumanoidModel, PlayerModel, AvatarRenderer, AnimationUtils and LivingEntityRenderer. PlayerPose works in radians and model pixels. Mat.pose converts model rotations to Moblab's Y-up coordinates. Keep the shoulder and hip pivots independent of the torso. HeldItem applies the hand basis, model display transform and item definition's local transform in order. ModelPart uses ZYX rotations and item displays use XYZ.

Set `MOBLAB_PORT` to a free port for an isolated service. Restart the service after compiling changes. Run `selftest.py --serial` for smaller single-client renders. PlayerTest checks measured positions and directions before comparing rendered pixels with [player-snapshots.json](player-snapshots.json). Investigate mismatches against the game formulas and inspect front, side, back and three-quarter sheets before changing any expected hashes. Keep generated pictures and game assets out of Git.
