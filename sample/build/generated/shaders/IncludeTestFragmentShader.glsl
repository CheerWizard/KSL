layout(location = 0) in vec2 in_uv;
layout(location = 1) in vec3 in_worldNormal;
layout(location = 2) in vec3 in_worldPos;

layout(location = 0) out vec4 out_color;


layout(set = 0, binding = 0) uniform IncludeTestCameraUniforms {
    vec3 position;
    mat4 viewMatrix;
    mat4 projMatrix;
} camera;

layout(set = 2, binding = 0) uniform IncludeTestLightUniforms {
    vec3 direction;
    vec3 color;
    float intensity;
} light;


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

float diffuse(vec3 normal, vec3 lightDir) {
    return max(0.0, dot(normalize(normal), normalize(unaryMinus(lightDir))));
}

float specular(vec3 normal, vec3 lightDir, vec3 viewDir, float shininess) {
    vec3 halfVec = normalize((unaryMinus(lightDir) + viewDir));
    float spec = max(0.0, dot(normalize(normal), halfVec));
    return pow(spec, shininess);
}

void main() {
    vec3 albedo = texture(sampler2D(albedoTex, albedoSampler), in_uv).xyz;
    vec3 linear = toLinear(albedo);
    float diff = diffuse(in_worldNormal, light.direction);
    vec3 viewDir = normalize((camera.position - in_worldPos));
    float spec = specular(in_worldNormal, light.direction, viewDir, 32.0);
    vec3 lit = (((linear * light.color) * light.intensity) * (diff + spec));
    vec3 gamma = toGamma(lit);
        out_color = vec4(gamma, 1.0);

}

