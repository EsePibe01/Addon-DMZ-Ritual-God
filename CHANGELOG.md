# Changelog

## 1.5.0
* **Divine Clash (golpes normales):** rediseñado el impacto de golpes normales para **God, Divine, Adrenaline y Glinds** con un anillo circular compacto (`ShockwaveVfxS2C` sutil en `1.35F` PvE / `1.75F` PvP) y chispas cerradas en el punto de contacto, manteniendo intactos los críticos y choques cataclísmicos.
* **Eliminación de destellos cegadores:** añadido `GodRitualShellEffectMixin` (cliente) y guarda en `GodRitualHelperMixin.shellAlpha` para suprimir el brillo/rayos blancos fuera del Ritual Divino activo (al revertir de SSJ God o entrar en Adrenaline).
* **Limpieza de partículas en Adrenaline:** eliminados `ParticleTypes.FLASH`, `EXPLOSION_EMITTER` y el pantallazo blanco en el salvamento letal.
* **Bloqueo de rayos blancos al descender/parpadear/fin de Adrenaline:** añadido `AuraRendererMixin` para cancelar `renderFusionFlash` cuando el jugador no está fusionado.
* **Cooperativo limpio y seguridad de red:** los choques cataclísmicos en PvE ya no empujan a otros jugadores ni aliados cercanos, el sacudón de cámara a espectadores se redujo a un pulso suave en ≤12 bloques, y `SyncAbsorbedGodKiS2C` usa `DistExecutor` con límite de lectura seguro.
