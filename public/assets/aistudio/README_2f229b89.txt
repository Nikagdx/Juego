CYBERCLUB — ORIGINAL CHARACTER ASSET STARTER PACK
==================================================

Contents
- 10 original, stylized low-poly character prototypes in GLB format.
- manifest.json with IDs, display names and descriptions.
- integration_example.js with a Three.js GLTFLoader example.
- Each model is a STATIC mesh (not rigged, no animations).

IMPORTANT
These are original procedural prototype meshes created for CyberClub. They are not copies
of existing game/anime characters. They are suitable for lobby previews, scale/material
testing and UI integration. For playable animated characters, add a humanoid skeleton,
skin weights, and animation clips in Blender or another 3D tool.

Android / Three.js notes
- Use GLTFLoader from three/addons/loaders/GLTFLoader.js.
- Load models on demand and dispose geometries/materials when no longer needed.
- Keep a single active preview model in the lobby.
- Use Draco/KTX2 only if your app has matching decoder/transcoder setup.
- Models use simple meshes and vertex colors; no external textures are required.

Scale
Approximate character height: 2.9 scene units. Set your game scale consistently.
Forward direction: -Y (visor/front faces -Y).
