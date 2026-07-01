struct VertexInput {
    float4 position [[attribute(0)]];
    float2 uv [[attribute(1)]];
};

struct VertexOutput {
    float2 uv [[user(uv)]];
};


struct CameraUniforms {
    float4x4 viewMatrix;
    float4x4 projMatrix;
};


vertex VertexOutput main(
    float4 position [[position]],
    uint vertexIndex [[vertex_id]],
    uint instanceIndex [[instance_id]],
    VertexInput input [[stage_in]]
) {
    float4 position = ((camera.projMatrix * camera.viewMatrix) * input.position);
    return VertexOutput(input.uv);
}
