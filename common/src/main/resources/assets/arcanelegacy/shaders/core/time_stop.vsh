#version 150

in vec3 Position;

out vec2 texCoord;

void main() {
    // 画面全体を覆う四角形（座標はそのままクリップ空間）
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    texCoord = Position.xy * 0.5 + 0.5;
}
