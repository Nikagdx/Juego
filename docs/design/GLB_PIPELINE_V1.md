# CYBERCLUB — Pipeline GLB/GLTF 2.0 (Paso 3)

Este documento define el estándar técnico real verificado contra los 4 modelos GLB auténticos del proyecto y el motor de renderizado **Filament / SceneView** en Android.

## 1. Modelos GLB reales verificados (CC0 1.0)

Repositorio fuente: `https://github.com/Nikagdx/Personajes` (rama `main`)  
Licencia: **CC0 1.0 Public Domain** (LBG Studios / `Base_Shibu_CC0.vrm`, verificado en `LICENCE.txt`).

| Archivo | Tamaño | Mallas | Skins | Joints | Materiales | Texturas | Clips | Altura (Y) | Origen Y (pies) |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `Kael_Ronin.glb` | 6.33 MB | 8 | 8 | 129 | 25 | 29 | 11 | 1.834 m | 0.000 m |
| `Nova_Valkyrie.glb` | 5.47 MB | 7 | 7 | 155 | 23 | 27 | 11 | 1.911 m | 0.000 m |
| `Lyra_Archmage.glb` | 5.68 MB | 7 | 7 | 162 | 22 | 27 | 11 | 2.051 m | 0.000 m |
| `Shade_Demon.glb` | 6.46 MB | 8 | 8 | 149 | 22 | 26 | 11 | 1.765 m | 0.000 m |

Extensiones usadas y soportadas: `KHR_materials_unlit`, `KHR_materials_emissive_strength`, `VRM`.

## 2. Clips de animación requeridos (11 exactos)

Los 4 modelos reales y el motor de combate (`Cyber3DCombatSceneView.kt`) / lobby (`Cyber3DView.kt`) utilizan exactamente estos 11 clips:

1. `idle` (loop)
2. `walk` (loop)
3. `run` (loop)
4. `jump` (una vez)
5. `shoot` (loop)
6. `run_shoot` (loop)
7. `reload` (loop)
8. `heal` (loop)
9. `crouch` (loop)
10. `slide` (una vez)
11. `death` (una vez, mantiene último fotograma)

## 3. Requisitos para añadir Miku, Ryo (Paso 4) y los otros 18 (Paso 5)

- **Formato:** glTF 2.0 binario (`.glb`) auténtico con cabecera mágica `glTF`, versión `2`, chunk JSON (`0x4E4F534A`) y texturas embebidas. No se aceptan archivos vacíos ni imágenes 2D renombradas.
- **Ubicación empaquetada opcional:** `app/src/main/assets/characters/<Nombre>.glb` (el caché `GlbModelCache` prioriza assets locales validados antes de descargar por HTTPS).
- **Escala y orientación:** sistema derecho Y-up, pies apoyados en `y = 0.0 m` (tolerancia ±0.08 m), altura recomendada `1.45–2.25 m` (se normaliza en runtime a `1.85 m`).
- **Rig/Skinning:** esqueleto humanoide completo compatible con `ModelNode.animator` (referencia verificada: 129–162 joints).
- **Peso recomendado Android:** `< 12 MB` por archivo `.glb`.

## 4. Validación y prueba en la app

- `app/src/main/java/com/example/game/GlbPipeline.kt` inspecciona la cabecera binaria de 20 bytes y el chunk JSON real (sin cargar texturas innecesarias en memoria) y genera `GlbValidationReport`.
- En el Lobby → **Inspeccionar** → pestaña **GLB 3D** se puede:
  - Consultar el informe real (versión, generador, mallas, skins, joints, materiales, texturas, altura Y, offset de pies, extensiones, licencia y advertencias).
  - Cambiar entre los 4 GLB reales para verificar carga.
  - Reproducir en vivo los 11 clips de animación esquelética con rotación 360° y zoom táctil.
- Pruebas JVM automatizadas en `app/src/test/java/com/example/GlbPipelineTest.kt`.

## 5. Estado de Paso 4 (Miku y Ryo) y Paso 6 (Armas)

- **Paso 4 — Miku y Ryo (PENDIENTE DE ASSETS REALES):** verificado el repositorio `Nikagdx/Personajes` (`main`) y `Nikagdx/Juego` (`cyberclub-personajes/personajes`) y el workspace local; todavía **no existen** `Miku.glb` ni `Ryo.glb`. No se crearon archivos `.glb` vacíos ni imágenes 2D renombradas. En cuanto estén disponibles, colocarlos en `app/src/main/assets/characters/` (o subirlos a GitHub) y validarlos con la pestaña **GLB 3D**.
- **Paso 6 — Inspección 360° de armas:** `ArmoryScreen` y `Cyber3DWeaponPreview` soportan giro libre 360° (yaw + pitch), zoom táctil con pellizco, botones `+`/`-`, toggle de auto-rotación, restablecer vista y vista previa de acabados/skins de color en tiempo real.

