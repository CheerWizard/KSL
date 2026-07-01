struct VertexOutput {
    @location(0) uv: vec2<f32>,
}

struct FragmentOutput {
    @location(0) color: vec4<f32>,
}


@fragment
fn main(
    @builtin(frag_coord) fragCoord: vec4<f32>,
    @builtin(front_facing) frontFacing: bool,
    input: VertexOutput
) -> FragmentOutput {
    let color: vec4<f32> = textureSample(albedo, sampler, input.uv);
    return FragmentOutput(color);
}

