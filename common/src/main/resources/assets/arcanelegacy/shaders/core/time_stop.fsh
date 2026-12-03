#version 150

uniform sampler2D ColorSampler;
uniform sampler2D DepthSampler;
uniform mat4 InvViewProj;
uniform vec3 Center;
uniform float Radius;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    vec4 color = texture(ColorSampler, texCoord);
    float depth = texture(DepthSampler, texCoord).r;
    // 奥行きから、この画素に写っている点の位置（カメラが原点）を求める
    vec4 p = InvViewProj * vec4(vec3(texCoord, depth) * 2.0 - 1.0, 1.0);
    vec3 pos = p.xyz / p.w;

    float inside = 1.0 - smoothstep(Radius - 0.4, Radius, distance(pos, Center));
    float gray = dot(color.rgb, vec3(0.299, 0.587, 0.114));
    vec3 result = mix(color.rgb, vec3(gray), inside);

    // 外から見たときは、球の輪郭を淡く光らせて境目を見せる（空を背にしても分かる）
    if (length(Center) > Radius) {
        float surface = length(pos);
        vec3 dir = pos / surface;
        float along = dot(dir, Center);
        float closest = sqrt(max(dot(Center, Center) - along * along, 0.0));
        if (along > 0.0 && closest < Radius) {
            float entry = along - sqrt(Radius * Radius - closest * closest);
            if (entry < surface) {
                result += vec3(0.35, 0.33, 0.4) * pow(closest / Radius, 12.0);
            }
        }
    }
    fragColor = vec4(result, color.a);
}
