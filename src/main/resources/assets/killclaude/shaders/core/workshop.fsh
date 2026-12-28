#version 150

uniform sampler2D Sampler0;
uniform vec3 Lamp;
uniform float Power;
uniform float Cold;
uniform vec3 Ambient;
uniform vec3 Outside;

in vec2 uv;
in vec3 tint;
in float shade;
in float glows;
in vec3 at;
in vec3 facing;

out vec4 fragColor;

const vec3 WINDOW = vec3(-26.0, 46.0, 54.0);
const vec3 WARM = vec3(1.0, 0.753, 0.478), GHOSTLY = vec3(0.75, 0.88, 1.0);

void main() {
    vec4 color = texture(Sampler0, uv);
    if (color.a < 0.1) discard;
    vec3 n = normalize(facing);
    vec3 toLamp = Lamp - at;
    float far = length(toLamp);
    float lamp = Power * (0.35 + 0.65 * max(dot(n, toLamp / far), 0.0)) * 2.3 / (1.0 + pow(far / 46.0, 2.6));
    vec3 toWindow = WINDOW - at;
    float off = length(toWindow);
    float window = (0.3 + 0.7 * max(dot(n, toWindow / off), 0.0)) / (1.0 + pow(off / 40.0, 2.0));
    vec3 light = Ambient * shade + mix(WARM, GHOSTLY, Cold) * lamp * mix(1.0, shade, 0.45) + Outside * window;
    fragColor = vec4(color.rgb * tint * mix(min(light, vec3(1.35)), vec3(1.0), glows), 1.0);
}
