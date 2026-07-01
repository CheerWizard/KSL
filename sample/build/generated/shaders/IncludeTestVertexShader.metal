struct IncludeTestVertexInput {
    float4 position [[attribute(0)]];
    float3 normal [[attribute(1)]];
    float2 uv [[attribute(2)]];
};

struct IncludeTestVertexOutput {
    float2 uv [[user(uv)]];
    float3 worldNormal [[user(worldNormal)]];
    float3 worldPos [[user(worldPos)]];
};


struct IncludeTestCameraUniforms {
    float3 position;
    float4x4 viewMatrix;
    float4x4 projMatrix;
};

struct IncludeTestObjectUniforms {
    float4x4 modelMatrix;
    float3x3 normalMatrix;
};


float saturate(float value) {
    return clamp(0.0, 1.0, value);
}

float luminance(float3 color) {
    return dot(color, float3(0.2126, 0.7152, 0.0722));
}

float3 toLinear(float3 color) {
    return pow(color, 2.2);
}

float3 toGamma(float3 color) {
    return pow(color, (1.0 / 2.2));
}

vertex IncludeTestVertexOutput main(
    float4 position [[position]],
    uint vertexIndex [[vertex_id]],
    uint instanceIndex [[instance_id]],
    IncludeTestVertexInput input [[stage_in]]
) {
    float4 worldPos = (object_.modelMatrix * input.position);
    float3 worldNormal = (object_.normalMatrix * input.normal.xyz);
    position = ((camera.projMatrix * camera.viewMatrix) * worldPos);
    float3 safeNormal = float3(saturate(worldNormal.x), saturate(worldNormal.y), saturate(worldNormal.z));
    return IncludeTestVertexOutput(input.uv, safeNormal, worldPos.xyz);
}
