struct IncludeTestVertexInput {
    @location(0) position: vec4<f32>,
    @location(1) normal: vec3<f32>,
    @location(2) uv: vec2<f32>,
}

struct IncludeTestVertexOutput {
    @location(0) uv: vec2<f32>,
    @location(1) worldNormal: vec3<f32>,
    @location(2) worldPos: vec3<f32>,
}


struct IncludeTestCameraUniforms {
    position: vec3<f32>,
    viewMatrix: mat4x4<f32>,
    projMatrix: mat4x4<f32>,
};
@group(0) @binding(0) var<uniform> camera: IncludeTestCameraUniforms;

struct IncludeTestObjectUniforms {
    modelMatrix: mat4x4<f32>,
    normalMatrix: mat3x3<f32>,
};
@group(1) @binding(0) var<uniform> object_: IncludeTestObjectUniforms;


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

@vertex
fn main(
    @builtin(position) position: vec4<f32>,
    @builtin(vertex_index) vertexIndex: u32,
    @builtin(instance_index) instanceIndex: u32,
    input: IncludeTestVertexInput
) -> IncludeTestVertexOutput {
    let worldPos: vec4<f32> = (object_.modelMatrix * input.position);
    let worldNormal: vec3<f32> = (object_.normalMatrix * input.normal.xyz);
    position = ((camera.projMatrix * camera.viewMatrix) * worldPos);
    let safeNormal: vec3<f32> = vec3<f32>(saturate(worldNormal.x), saturate(worldNormal.y), saturate(worldNormal.z));
    return IncludeTestVertexOutput(input.uv, safeNormal, worldPos.xyz);
}

