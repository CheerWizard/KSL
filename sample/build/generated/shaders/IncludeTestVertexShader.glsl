layout(location = 0) in vec4 in_position;
layout(location = 1) in vec3 in_normal;
layout(location = 2) in vec2 in_uv;

layout(location = 0) out vec2 out_uv;
layout(location = 1) out vec3 out_worldNormal;
layout(location = 2) out vec3 out_worldPos;


layout(set = 0, binding = 0) uniform IncludeTestCameraUniforms {
    vec3 position;
    mat4 viewMatrix;
    mat4 projMatrix;
} camera;

layout(set = 1, binding = 0) uniform IncludeTestObjectUniforms {
    mat4 modelMatrix;
    mat3 normalMatrix;
} object_;


float saturate(float value) {
    return clamp(0.0, 1.0, value);
}

float luminance(vec3 color) {
    return dot(color, vec3(0.2126, 0.7152, 0.0722));
}

vec3 toLinear(vec3 color) {
    return pow(color, 2.2);
}

vec3 toGamma(vec3 color) {
    return pow(color, (1.0 / 2.2));
}

void main() {
    vec4 worldPos = (object_.modelMatrix * in_position);
    vec3 worldNormal = (object_.normalMatrix * in_normal.xyz);
    gl_Position = ((camera.projMatrix * camera.viewMatrix) * worldPos);
    vec3 safeNormal = vec3(saturate(worldNormal.x), saturate(worldNormal.y), saturate(worldNormal.z));
        out_uv = in_uv;
    out_worldNormal = safeNormal;
    out_worldPos = worldPos.xyz;

}

