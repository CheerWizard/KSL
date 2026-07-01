struct IncludeTestVertexOutput {
    float2 uv [[user(uv)]];
    float3 worldNormal [[user(worldNormal)]];
    float3 worldPos [[user(worldPos)]];
};

struct IncludeTestFragmentOutput {
    float4 color [[user(color)]];
};


struct IncludeTestCameraUniforms {
    float3 position;
    float4x4 viewMatrix;
    float4x4 projMatrix;
};

struct IncludeTestLightUniforms {
    float3 direction;
    float3 color;
    float intensity;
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

float diffuse(float3 normal, float3 lightDir) {
    return max(0.0, dot(normalize(normal), normalize(unaryMinus(lightDir))));
}

float specular(float3 normal, float3 lightDir, float3 viewDir, float shininess) {
    float3 halfVec = normalize((unaryMinus(lightDir) + viewDir));
    float spec = max(0.0, dot(normalize(normal), halfVec));
    return pow(spec, shininess);
}

fragment IncludeTestFragmentOutput main(
    float4 fragCoord [[frag_coord]],
    bool frontFacing [[front_facing]],
    IncludeTestVertexOutput input [[stage_in]]
) {
    float3 albedo = albedoTex.sample(albedoSampler, input.uv).xyz;
    float3 linear = toLinear(albedo);
    float diff = diffuse(input.worldNormal, light.direction);
    float3 viewDir = normalize((camera.position - input.worldPos));
    float spec = specular(input.worldNormal, light.direction, viewDir, 32.0);
    float3 lit = (((linear * light.color) * light.intensity) * (diff + spec));
    float3 gamma = toGamma(lit);
    return IncludeTestFragmentOutput(float4(gamma, 1.0));
}
