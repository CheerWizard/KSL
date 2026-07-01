layout(location = 0) in vec4 in_position;
layout(location = 1) in vec2 in_uv;

layout(location = 0) out vec2 out_uv;


layout(set = 0, binding = 0) uniform CameraUniforms {
    mat4 viewMatrix;
    mat4 projMatrix;
} camera;


void main() {
    vec4 position = ((camera.projMatrix * camera.viewMatrix) * in_position);
        out_uv = in_uv;

}

