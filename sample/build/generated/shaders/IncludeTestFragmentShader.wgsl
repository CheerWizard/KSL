struct IncludeTestVertexOutput {
    @location(0) uv: vec2<f32>,
    @location(1) worldNormal: vec3<f32>,
    @location(2) worldPos: vec3<f32>,
}

struct IncludeTestFragmentOutput {
    @location(0) color: vec4<f32>,
}


struct IncludeTestCameraUniforms {
    position: vec3<f32>,
    viewMatrix: mat4x4<f32>,
    projMatrix: mat4x4<f32>,
};
@group(0) @binding(0) var<uniform> camera: IncludeTestCameraUniforms;

struct IncludeTestLightUniforms {
    direction: vec3<f32>,
    color: vec3<f32>,
    intensity: f32,
};
@group(2) @binding(0) var<uniform> light: IncludeTestLightUniforms;


fn saturate(value: f32) -> f32 {
    return clamp(0.0, 1.0, value);
}

fn luminance(color: vec3<f32>) -> f32 {
    return dot(color, vec3<f32>(0.2126, 0.7152, 0.0722));
}

fn toLinear(color: vec3<f32>) -> vec3<f32> {
    return pow(color, 2.2);
}

fn toGamma(color: vec3<f32>) -> vec3<f32> {
    return pow(color, (1.0 / 2.2));
}

fn diffuse(normal: vec3<f32>, lightDir: vec3<f32>) -> f32 {
    return max(0.0, dot(normalize(normal), normalize(unaryMinus(lightDir))));
}

fn specular(normal: vec3<f32>, lightDir: vec3<f32>, viewDir: vec3<f32>, shininess: f32) -> f32 {
    let halfVec: vec3<f32> = normalize((unaryMinus(lightDir) + viewDir));
    let spec: f32 = max(0.0, dot(normalize(normal), halfVec));
    return pow(spec, shininess);
}

@fragment
fn main(
    @builtin(frag_coord) fragCoord: vec4<f32>,
    @builtin(front_facing) frontFacing: bool,
    input: IncludeTestVertexOutput
) -> IncludeTestFragmentOutput {
    let albedo: vec3<f32> = textureSample(albedoTex, albedoSampler, input.uv).xyz;
    let linear: vec3<f32> = toLinear(albedo);
    let diff: f32 = diffuse(input.worldNormal, light.direction);
    let viewDir: vec3<f32> = normalize((camera.position - input.worldPos));
    let spec: f32 = specular(input.worldNormal, light.direction, viewDir, 32.0);
    let lit: vec3<f32> = (((linear * light.color) * light.intensity) * (diff + spec));
    let gamma: vec3<f32> = toGamma(lit);
    return IncludeTestFragmentOutput(vec4<f32>(gamma, 1.0));
}

