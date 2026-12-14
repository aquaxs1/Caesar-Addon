# Code and assets from SoberClient

Caesar 2.2.1 takes over these visuals from **SoberClient Free 1.0.0** by **Violet** (GPL-3.0-only,
discord.gg/soberclient). Caesar is GPL-3.0 as well, so the code is used under the same license.

| Caesar module | From SoberClient | What was changed |
|---|---|---|
| Font Changer (`GameFontModule`, `GameFontMixin`) | "Game Font" option of the Click GUI, `TextRendererMixin` | Own module, Consolas left out |
| Anticheat Status (`AnticheatStatusModule`) | Anti Cheat module, `AcOffFeed`, `AcStatusCard` | Caesar HUD card, beams drawn with Caesar's world quads |
| Custom Totems (`CustomTotemsModule`, `TotemModelMixin`) | Custom Totems module, `ItemModelManagerMixin`, totem textures and models | Style picker as a Caesar mode setting |
| Freelook Animations (`FreelookAnim`, `FreelookAnimMixin`, `FreelookScrollMixin`) | Freelook module (glide in/out, scroll zoom, smoothness) | Since 2.2.2 built into Caesar's own Freelook module as extra settings |
| Menu Animations (`MenuAnimationModule`, `MenuAnimationMixin`) | Panel open animation curves (`WheelMenuAnim`, `PanelScreen`) | Rebuilt for Caesar's ImGui menu |
| Wings & Crown (`WingsCrownModule`, `AccessoryMesh`, `AccessoryLayer`) | Custom Accessories module, `AccessoryMesh`, `AccessoryFeature` | Gold/red Caesar colours |
| Capes (`CapesModule`, `CapeTexture`) | Capes module, `CapeTexture` | Caesar eagle, wordmark and laurel artwork instead of the Sober logo |
| Jelly Blocks (`JellyBlocksModule`) | Jelly Blocks module | Colour setting |

The fonts in `assets/caesar/font/game` are bundled unmodified under their own licenses, see `FONT-LICENSES.txt`.
The Skin Changer is not taken over: Caesar already has the same module from Anubis.
