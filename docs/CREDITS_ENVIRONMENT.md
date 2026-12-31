# Créditos y licencias de escenario 3D (CYBERCLUB)

Estos archivos son **exclusivamente de escenario** (no se modifica ni reemplaza ningún `.glb` de personajes).

## 1. Modelos y texturas CC0 1.0 (Poly Haven — descarga automática 1K)
Se obtienen desde la API pública oficial de Poly Haven (`https://api.polyhaven.com/files/<id>`) en resolución **1K** y se almacenan en caché local del teléfono (o pueden empaquetarse en `app/src/main/assets/environment/`):

| Recurso | Tipo | Licencia | Enlace |
|---|---|---|---|
| `pine_tree_01` | Árbol pino | CC0 1.0 | https://polyhaven.com/a/pine_tree_01 |
| `fir_tree_01` | Árbol abeto | CC0 1.0 | https://polyhaven.com/a/fir_tree_01 |
| `tree_small_02` | Árbol mediano | CC0 1.0 | https://polyhaven.com/a/tree_small_02 |
| `island_tree_01` | Árbol costero | CC0 1.0 | https://polyhaven.com/a/island_tree_01 |
| `boulder_01` | Roca / peñasco | CC0 1.0 | https://polyhaven.com/a/boulder_01 |
| `coastal_cliff_04` | Acantilado / ladera | CC0 1.0 | https://polyhaven.com/a/coastal_cliff_04 |
| `wooden_crate_01` | Caja de madera | CC0 1.0 | https://polyhaven.com/a/wooden_crate_01 |
| `wooden_crate_02` | Caja de madera | CC0 1.0 | https://polyhaven.com/a/wooden_crate_02 |
| `barrel_01` | Barril metálico | CC0 1.0 | https://polyhaven.com/a/barrel_01 |
| `wooden_barrels_01` | Barriles de madera | CC0 1.0 | https://polyhaven.com/a/wooden_barrels_01 |
| `grass_ground` | Textura césped 1K | CC0 1.0 | https://polyhaven.com/a/grass_ground |
| `asphalt_02` | Textura asfalto 1K | CC0 1.0 | https://polyhaven.com/a/asphalt_02 |
| `brown_mud_leaves_01` | Textura tierra/bosque 1K | CC0 1.0 | https://polyhaven.com/a/brown_mud_leaves_01 |
| `rock_boulder_dry` | Textura roca 1K | CC0 1.0 | https://polyhaven.com/a/rock_boulder_dry |
| `coast_sand_rocks_02` | Textura arena/costa 1K | CC0 1.0 | https://polyhaven.com/a/coast_sand_rocks_02 |
| `gravel` | Textura grava 1K | CC0 1.0 | https://polyhaven.com/a/gravel |

## 2. Casas y montañas CC-BY (colocar manualmente en `app/src/main/assets/environment/`)
Sketchfab requiere iniciar sesión para descargar `.glb`, por lo que estos archivos no pueden bajarse automáticamente sin cuenta. Al subirlos con estos nombres exactos en `app/src/main/assets/environment/`, el juego los carga e instancia automáticamente:

| Archivo esperado | Modelo / Autor | Licencia |
|---|---|---|
| `house_rural_brick.glb` | Rural Brick House with Barn — *Vitalii.Sandula* | CC Attribution (CC-BY) |
| `house_old_realistic.glb` | Old House Realistic Low-poly — *DrFeelgood* | CC Attribution (CC-BY) |
| `house_brick_lowpoly.glb` | Low Poly Brick House — *Spinowalls3D* | CC Attribution (CC-BY) |
| `house_suburban.glb` | Suburban House — *Godspeed* | CC Attribution (CC-BY) |
| `mountain_terrain.glb` | 3d MOUNTAIN TERRAIN — *rihbmag002* | CC Attribution (CC-BY) |
| `mountain_snow.glb` | Snow mountain — *Dmitry (@jam3d)* | CC Attribution (CC-BY) |
| `mountain_range.glb` | 3D mountains — *JustBlendOut* | CC Attribution (CC-BY) |

> Mantén las texturas de cada `.glb` en **1K** (o comprimidas) para rendimiento fluido en teléfono y respetar los límites de tamaño de GitHub Actions.
