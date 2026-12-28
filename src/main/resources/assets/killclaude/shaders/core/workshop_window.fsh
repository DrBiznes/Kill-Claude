#version 150

// A photo of the hub, seen from the workshop: by night with stars and a moon, or by day.
uniform sampler2D Sampler0;
uniform float Time;
uniform float Day;

in vec2 uv;

out vec4 fragColor;

const vec2 GRID = vec2(150.0, 84.0);

float random(vec2 p) {
    return fract(sin(dot(p, vec2(12.9, 78.2))) * 43758.5);
}

void main() {
    vec3 photo = texture(Sampler0, uv).rgb;
    float up = 1.0 - uv.y;
    // The photo's blue sky is taken out and ours put in.
    float sky = smoothstep(0.12, 0.3, photo.b - photo.r) * step(0.45, up);
    vec3 night = mix(vec3(0.62, 0.36, 0.44), vec3(0.1, 0.13, 0.34), smoothstep(0.45, 0.8, up));
    vec2 cell = floor(vec2(uv.x, up) * GRID);
    float star = step(0.988, random(cell)) * (0.5 + 0.5 * sin(Time * 1.5 + random(cell + 7.0) * 40.0));
    night += star * vec3(0.9, 0.9, 1.0) * smoothstep(0.5, 0.75, up);
    vec2 moon = abs(floor((vec2(uv.x, up) - vec2(0.655, 0.78)) * GRID));
    if (max(moon.x, moon.y) < 4.0) night = vec3(0.95, 0.93, 0.84);
    vec3 morning = mix(vec3(1.0, 0.83, 0.62), vec3(0.5, 0.7, 0.98), smoothstep(0.45, 0.95, up));
    fragColor = vec4(mix(mix(photo * vec3(0.34, 0.4, 0.66), night, sky), mix(photo * vec3(1.1, 0.95, 0.85), morning, sky), Day), 1.0);
}
