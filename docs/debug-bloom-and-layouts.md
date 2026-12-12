# Bloom source and MRT/OIT layout checks (26.4 port)

This note covers the two debug features added for the 26.4 port. Both are off by
default and only turn on with a system property or a command.

## Bloom source

`veil:bloom` is the input of the bloom pipeline. Before this change nothing filled
it, so `veil:core/bloom` failed with `Shader framebuffer is unavailable: veil:bloom`.

Veil now does two things:

- `VeilBloomRenderer.ensureTarget()` allocates `veil:bloom` at the main color size
  as soon as the renderer loads, and again after a window resize. A mod can still
  fill it with a render type whose `output` is `veil:bloom`.
- The new pipeline `veil:core/bloom_extract` fills `veil:bloom` from the world
  color with the `veil:core/bloom_extract` shader (bright pixel extraction), then
  runs the same blur chain and composite as `veil:core/bloom`.

Turn the source on at startup:

```
-Dveil.debug.bloom=true
```

or add it at runtime, which needs no restart:

```
/veil post_processing add <player> veil:core/bloom_extract
/veil post_processing remove <player> veil:core/bloom_extract
```

The extract shader keeps pixels above 0.65 brightness and writes the mask into
alpha, because `veil:core/bloom` only blooms where alpha is 1.

## MRT and OIT layouts

Two debug pipelines request the dynamic buffers (`albedo`, `normal`), so the world
pass writes several render targets and the OIT accumulation pass appends its
property targets:

- `veil:core/debug_mrt_passthrough` copies the world color and changes nothing
  else. Use it to prove that the image stays correct with the layouts active.
- `veil:core/debug_mrt` shows the buffers over the full frame: the left half is
  the albedo target, the right half is the normal target.

The device allows four color attachments, so at most two dynamic buffers can be
requested next to the coverage target; Veil logs a warning and refuses more.

Turn the layout check on at startup:

```
-Dveil.debug.layouts=true
```

The visualizer is added by hand:

```
/veil post_processing add <player> veil:core/debug_mrt
```

OIT property accumulation only runs when the vanilla option "Improved
Transparency" (`improvedTransparency` in `options.txt`) is on. With that option on
and the buffers requested, transparent geometry goes through the native OIT
graph and Veil resolves its properties into the same MRT targets.

## Resource reload

`/veil debug reload_resources` runs the same reload path as `F3+T`. The active
post pipeline list survives a reload, and `PostProcessingManager.apply` installs
the debug pipelines again after it. A pipeline added after a reload still renders.

## What the in-game check proved

Captures live in `26.4Fabric/captures/veil/`.

- Bloom works: `01-bloom-off.png` and `02-bloom-on.png` are the same spot
  (`-147 98 111`, midnight, glowstone wall against a dark sky, no post pipeline
  added). The second one has the halo and the lit ground and glass.
- The MRT/OIT layouts do not break the frame: `03-layouts-passthrough.png` shows
  glass and ice correct with two color targets and the OIT pass extended.
- The MRT payloads hold real data: `04-mrt-targets-before-fix.png` has empty
  targets, `04-mrt-targets-after-fix.png` has the albedo half filled with block
  textures and the normal half filled with the real face orientation (violet is a
  face towards the camera, green a face towards the sky). See the next section.
- Reload is stable: `06-after-reload-added.png` is taken after a reload and after
  a pipeline was added again; the frame is correct and the bloom halo is still
  there. `05-after-reload.png` is the frame right after the reload.
- No exception came from Veil in the 254-line log of that session: zero stack
  frames under `foundry.veil`, zero `ERROR`/`FATAL` lines that mention Veil. The
  four exceptions in the log are the offline account ones (`401` on
  `/player/attributes`, Realms `SignedJWT`).

All captures were taken again on the build that fills the payloads.

### MRT payloads for the native terrain pass

The world pass of 26.4 is `core/terrain`, and its shape is why the targets used to
stay empty:

- The pass is extended: `dynamic select: attachments=2 mask=3 matches=true`, and
  the coverage variant has four color targets.
- The terrain vertex format is **not** empty. It is
  `VertexFormat[ChunkPosition, ChunkVisibility, BufferStartOffsets]`. It has no
  `Color`, `Normal` or `Position` attribute, because `terrain.vsh` decodes the
  vertex from `TerrainVertexBuffer` inside the shader.
- `DynamicBufferProcessor` only injected when the format contained one of those
  names, so terrain received nothing. Only `NativeDynamicCoverageProcessor` wrote
  the targets: it set `Payload.w` (coverage) and left `Payload.xyz` at zero.

The attribute path stays. Two fallbacks cover the attribute-less case:

- Normal: when the format has no normal and the vertex shader has a `pos` or
  `Position` variable, the processor passes `ModelViewMat * vec4(pos, 1.0)` and the
  fragment takes `normalize(cross(dFdx, dFdy))`. The fragment reads the decision
  from the program data, because its own source has no `pos` field.
- Albedo: when the vertex stage has no tint to pass through, the fragment writes
  its `Sampler0` sample to the albedo target. The terrain albedo is therefore the
  base texture, without a vertex tint.

`-Dveil.debug.dynamic=true` logs one line per processed stage and one line per
fragment:

```
dynamic source: core/terrain fragment format=VertexFormat[ChunkPosition, ChunkVisibility, BufferStartOffsets] mask=2
dynamic outputs: core/terrain mask=2 produced=3
```

`produced` is the mask of the payload outputs that the shader now really writes.
After the fix the world pass reports `mask=2 produced=3`, and `core/entity`
reports `mask=3 produced=3`.

Two notes from that session:

- One capture taken right after a pipeline was added came out black. The next
  capture of the same state was correct, so this is a capture race, not render
  state.
- The only Veil warning left is unrelated to targets:
  `Requested post effect does not exist: minecraft:end_of_frame`.
