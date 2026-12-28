#version 150

// Claude's workshop behind the main menu (client/menu/workshop). Vertices come in place already.
in vec3 Position;
in vec2 UV0;
in vec4 Color;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 uv;
out vec3 tint;
out float shade;
out float glows;
out vec3 at;
out vec3 facing;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    uv = UV0;
    at = Position;
    facing = Normal;
    tint = Color.rgb * 2.0;
    glows = step(0.9, Color.a);
    shade = Color.a * 2.0;
}
