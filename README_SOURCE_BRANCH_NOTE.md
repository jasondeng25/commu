This uploaded source is the older armor-stand overlay branch.

What was added in this package:
- CitizensIdentityProbeService
- startup + player-join + Citizens-enable delayed probes
- reflection-based logging for SkinTrait, NPC metadata, and entity gameProfile-like methods

Purpose:
- verify what Citizens exposes at runtime for PLAYER NPCs in THIS source branch
- avoid guessing whether identity should come from entity UUID, skin name, cached skin UUID name, or gameProfile
