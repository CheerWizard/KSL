layout(location = 0) in vec2 in_uv;

layout(location = 0) out vec4 out_color;


void main() {
    vec4 color = texture(sampler2D(albedo, sampler), in_uv);
        out_color = color;

}

