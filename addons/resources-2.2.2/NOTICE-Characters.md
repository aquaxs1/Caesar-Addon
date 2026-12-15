# Bundled 3D characters

The client copies these models once into `config/caesar/characters` for the 3D Character module.

| File | Model | Author | License |
|------|-------|--------|---------|
| Robot.glb | RobotExpressive (three.js example model) | Tomás Laulhé (Quaternius), modifications by Don McCurdy | CC0 1.0 |
| Aiko.glb | VRM1_Constraint_Twist_Sample | (c) 2022 pixiv Inc. | VRM Public License 1.0 (https://vrm.dev/licenses/1.0/): redistribution and modification allowed |

Changes to Aiko.glb: renamed; the normal, specular and thumbnail images were replaced with 1x1 placeholders to make the
file smaller (Minecraft's renderer does not use them). Geometry, rig and colour textures are unchanged.

Sources:
- https://github.com/mrdoob/three.js/tree/r170/examples/models/gltf/RobotExpressive
- https://github.com/vrm-c/vrm-specification/tree/master/samples/VRM1_Constraint_Twist_Sample
