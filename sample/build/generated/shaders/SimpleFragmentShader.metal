struct VertexOutput {
    float2 uv [[user(uv)]];
};

struct FragmentOutput {
    float4 color [[user(color)]];
};


fragment FragmentOutput main(
    float4 fragCoord [[frag_coord]],
    bool frontFacing [[front_facing]],
    VertexOutput input [[stage_in]]
) {
    float4 color = albedo.sample(sampler, input.uv);
    return FragmentOutput(color);
}
