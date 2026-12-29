// Three.js GLB preview example (ES modules)
import * as THREE from 'three';
import { GLTFLoader } from 'three/addons/loaders/GLTFLoader.js';

const loader = new GLTFLoader();

export async function loadCyberClubSkin(scene, skinId) {
  const url = `/assets/skins/${skinId}.glb`;
  const gltf = await loader.loadAsync(url);
  const character = gltf.scene;
  character.position.set(0, 0, 0);
  character.scale.setScalar(1);
  character.traverse((obj) => {
    if (obj.isMesh) {
      obj.castShadow = true;
      obj.receiveShadow = true;
    }
  });
  scene.add(character);
  return character;
}

// Example:
// const character = await loadCyberClubSkin(scene, '01_Neon_Sakura');
