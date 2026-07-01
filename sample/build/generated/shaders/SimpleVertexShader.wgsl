struct VertexInput {
    @location(0) position: vec4<f32>,
    @location(1) uv: vec2<f32>,
}

struct VertexOutput {
    @location(0) uv: vec2<f32>,
}


struct CameraUniforms {
    viewMatrix: mat4x4<f32>,
    projMatrix: mat4x4<f32>,
};
@group(0) @binding(0) var<uniform> camera: CameraUniforms;


@vertex
fn main(
    @builtin(position) position: vec4<f32>,
    @builtin(vertex_index) vertexIndex: u32,
    @builtin(instance_index) instanceIndex: u32,
    input: VertexInput
) -> VertexOutput {
    let position: vec4<f32> = ((camera.projMatrix * camera.viewMatrix) * input.position);
    return VertexOutput(input.uv);
}

