# Pue2D-Rework SDK Documentation

> **Note on accuracy**: This documentation is written from the module and package layout of the current `pue2d-rework` fork (including the new `gl/es2` and `animation/skeleton` additions). Where a detail depends on exact signatures in the source — method parameters, constructor variants, field names — it is marked with **[verify]** so you can confirm against the code before publishing.

---

## 1. What the SDK Is

The SDK is the reusable library module of Pue2D-Rework: a 2D rendering and game framework for Android. It is consumed as a library dependency by game/app modules and exposes:

- A **display-list** scene model (`Stage` → `DisplayGroup` → `DisplayObject`)
- A **pluggable renderer** with an OpenGL-ES 1.x path and an OpenGL-ES 2.0 path
- Higher-level subsystems: particles, UI/layout, tween and skeletal animation, pathfinding, physics, asset loading, bitmap text

The SDK is deliberately low-level: you construct scenes in code and the SDK handles the GL surface, draw loop, batching, and resource lifecycle.

---

## 2. Module and Package Layout

| Package | Role |
|---|---|
| `com.funzio.pure2D` | Core types: `DisplayObject`, `BaseDisplayObject`, `Container`, `BaseScene`, `Stage`, `BaseStage` |
| `com.funzio.pure2D.gl.gl10` | OpenGL-ES 1.x renderer: `GLState`, `BlendFunc`, texture/state management |
| `com.funzio.pure2D.gl.es2` | OpenGL-ES 2.0 renderer: `Es2GL`, `Es2SurfaceView`, `ShaderEffect`, `RenderStats` **[verify names]** |
| `com.funzio.pure2D.shapes` | `Sprite`, `Sprite9`, `Polyline`, `Clip`, mesh-based shapes |
| `com.funzio.pure2D.containers` | `DisplayGroup`, `LinearGroup`, `Wheel3D`, layout containers |
| `com.funzio.pure2D.animators` | `TrajectoryAnimator`, `VelocityAnimator`, tween/sequence animators |
| `com.funzio.pure2D.animation.skeleton` | Skeletal animation: `AniSkeleton`, `AniFile` **[verify names]** |
| `com.funzio.pure2D.particles` | Particle system, emitters, Nova-style particle configs |
| `com.funzio.pure2D.ui` | `Page`, `Button`, `UIManager`, constraint/layout system |
| `com.funzio.pure2D.geom` | `Point3D` and other geometry primitives |
| `com.funzio.pure2D.loaders` | Async/background asset loading **[verify package path]** |
| `com.funzio.pure2D.physics` (plugin) | Box2D integration **[verify package path]** |
| `com.funzio.pure2D.path` | Grid and A\* pathfinding **[verify package path]** |

---

## 3. Integrating the SDK

### 3.1 As a Gradle module dependency

Add the SDK module as a project dependency in your app module:

```groovy
// app/build.gradle
dependencies {
    implementation project(':pure2D')   // adjust to your module name
}
```

### 3.2 As a local AAR

If you publish the SDK as an artifact:

```groovy
dependencies {
    implementation files('libs/pue2d-sdk.aar')
}
```

### 3.3 Build requirements

- Gradle wrapper is included; open with a recent Android Studio and let it sync.
- Confirm `compileSdkVersion` / `targetSdkVersion` in the module's `build.gradle` against your current SDK. **[verify]**
- The ES 2.0 renderer path requires a device/emulator with an ES 2.0 context; the ES 1.x path requires an ES 1.x context.

---

## 4. Bootstrapping the SDK

The entry point is the `Stage`. `BaseStage` is a `GLSurfaceView` subclass that implements `Stage`, so it can be set directly as an Activity's content view.

```java
public class GameActivity extends Activity {
    private Stage stage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        stage = new BaseStage(this);      // [verify constructor variant]
        setContentView(stage);

        // Attach content after the stage is created
        Sprite hero = new Sprite();
        hero.setTexture(texture);
        hero.setPosition(100, 200);
        stage.addChild(hero);
    }

    @Override
    protected void onResume() {
        super.onResume();
        stage.onResume();                 // [verify lifecycle method names]
    }

    @Override
    protected void onPause() {
        stage.onPause();                  // [verify]
        super.onPause();
    }
}
```

### Lifecycle rules

- Construct and mutate the display tree on the **UI thread**.
- The SDK drives `draw()` from the GL render thread; do not touch GL resources (`Texture`, shaders) from the UI thread outside the SDK's resource APIs.
- Pair `onResume` / `onPause` with the Stage so the GL surface and animation clock are paused correctly. **[verify exact method names]**

---

## 5. Rendering: ES 1.x vs ES 2.0

The SDK provides two rendering backends behind the same display-list API.

| | ES 1.x (`gl.gl10`) | ES 2.0 (`gl.es2`) |
|---|---|---|
| Context | Fixed-function pipeline | Programmable shaders |
| Status on modern Android | Deprecated | Preferred |
| Effects | `BlendFunc` / GL state only | Custom shaders via `ShaderEffect` |
| Setup | Default `BaseStage` path | `Es2SurfaceView` / ES2 stage variant **[verify]** |

### Choosing a backend

- Use the **ES 2.0** path for new projects and modern devices.
- Keep the **ES 1.x** path only if you must support devices without ES 2.0.

### ES 2.0 shader effects (conceptual)

```java
// Conceptual — verify class/method names in gl.es2
ShaderEffect effect = new ShaderEffect(vertexShaderSrc, fragmentShaderSrc);
sprite.setEffect(effect);   // [verify: how effects are attached to DisplayObjects]
```

### Render stats

`RenderStats` (in `gl.es2`) exposes per-frame counters — draw calls, triangles, texture binds — for profiling. Read it once per frame from your update loop and log or render it to a debug overlay. **[verify available fields]**

---

## 6. Display List Core

### 6.1 `DisplayObject`

Top-level interface for anything renderable.

Common operations:

- `setAlpha(float)` / `getAlpha()`
- `setBlendFunc(BlendFunc)`
- `setAlive(boolean)` — controls whether the object ticks each frame
- `setPerspectiveEnabled(boolean)`
- `draw(GLState)` — called by the Stage; do not call directly
- Lifecycle hooks: `onAdded(Container)`, `onRemoved(Container)`, `onCreateChildren(UIManager)`

### 6.2 `Container` / `DisplayGroup`

- `addChild(DisplayObject)`, `addChildAt(DisplayObject, int)`, `removeChild(DisplayObject)`, `removeAll()`
- Children inherit transform and alpha from the parent unless overridden. **[verify inheritance behavior]**

### 6.3 `BaseScene`

Scene-level controls:

- `isClippingEnabled()` / clipping toggles for scroll and mask regions
- `setDefaultBlendFunc(BlendFunc)`
- `getObjectTree()` for debugging the hierarchy

---

## 7. Shapes and Meshes

### 7.1 `Sprite`

- `setTexture(Texture)` / `setAtlasFrame(AtlasFrame)` — standalone texture or atlas frame
- `set9PatchEnabled(boolean)` / `set9Patches(float, float, float, float)` — nine-patch for UI
- Per-vertex alpha on mesh objects: `setAlphaAt(int, float)`

### 7.2 `Sprite9`

Nine-patch sprite for scalable UI panels.

### 7.3 `Polyline` / `Clip`

Line and clip-path shapes for vector-style drawing and masking. **[verify capabilities]**

---

## 8. Animation

### 8.1 Tween

The SDK includes a tween library for property easing and sequences. Use it for UI transitions and simple property animation.

```java
// Conceptual — verify exact builder API
Tween.to(sprite, 300, new PropertyValuesHolder("x", 100f, 500f))
     .ease(Tween.EASE_OUT)
     .start();
```

### 8.2 Animators

`TrajectoryAnimator` and `VelocityAnimator` drive motion over time without per-frame manual math.

### 8.3 Skeletal animation

The `animation/skeleton` package provides bone-based animation:

- `AniSkeleton` — the skeleton instance and its animation playback
- `AniFile` — the parsed animation data (bones, frames, attachments)

Typical flow:

1. Load the `AniFile` from assets.
2. Create an `AniSkeleton` from it.
3. Set the current animation by name, set loop/play state.
4. Add the skeleton to a `DisplayGroup`.

**[verify]**: the exact file formats supported, the API for setting animation name/speed/loop, and how skeleton attachments resolve textures.

---

## 9. Particle System

- Built-in particle emitters driven by Nova-style particle configuration.
- Configure emission rate, lifespan, velocity, and blend mode.
- Particles batch into the same draw pass as other sprites. **[verify]**

---

## 10. UI and Layout

- `UIManager` — root coordinator for UI trees; `onCreateChildren(UIManager)` is the hook for programmatic UI construction.
- `Page` — screen container.
- `Button` — interactive control.
- **Constraint system** — declarative layout constraints for positioning and sizing relative to parents and siblings.

**[verify]**: available constraint types, how touch events are dispatched and consumed, and whether `UIManager` must be attached to the `Stage`.

---

## 11. Asset Loading

The SDK provides background/asynchronous loading to avoid blocking the UI thread. Typical pattern:

1. Submit a load request for a texture, atlas, font, or animation file.
2. On completion callback, create the resource object and attach it to display objects.
3. Dispose when no longer needed.

**[verify]**: the loader class names, callback signatures, caching behavior, and disposal requirements.

---

## 12. Pathfinding

- Grid-based system with simple A\* search.
- Define a grid (walkable/blocked cells), run the search, receive a path, and feed it to a `TrajectoryAnimator` for movement.

**[verify]**: grid construction API and path result type.

---

## 13. Physics

- Box2D integration as a plugin.
- Wrap Box2D bodies and fixtures, and sync them to `DisplayObject` transforms each frame.

**[verify]**: the plugin package path and the sync/bridge class names.

---

## 14. Bitmap Fonts and Text

- Bitmap font rendering with support for TexturePacker-style atlas formats.
- Use for score displays and dialogs where crisp pixel fonts are wanted.

**[verify]**: text object class name and font descriptor format.

---

## 15. Threading and Lifecycle Rules

- **UI thread**: construct and mutate the display tree; create/destroy user objects.
- **GL thread**: all `draw()` calls and raw GL state changes happen here.
- **Background loaders**: asset decoding runs off both threads; deliver results back on the UI thread before attaching to display objects.
- **Pause/resume**: forward to the Stage so the animation clock and GL surface pause correctly. **[verify method names]**

---

## 16. Performance Guidelines

- Prefer **texture atlases** over many standalone textures to keep texture binds low.
- Keep `setAlive(false)` on static objects so they skip per-frame updates.
- Use `RenderStats` to find draw-call and triangle hot spots before optimizing. **[verify fields]**
- Reuse particle emitters rather than recreating them.
- Avoid creating textures or shaders during gameplay; load up front.
- Batch sprites sharing the same texture and blend mode.

---

## 17. Compatibility Notes

- **ES 1.x**: fixed-function, deprecated on current Android. Maintained for legacy device support.
- **ES 2.0**: preferred path; requires ES 2.0 context.
- **Refactor status**: the repository is in an active large refactor. Treat any API marked **[verify]** as potentially in flux, and pin your app to a known-good commit until the refactor stabilizes.

---

## 18. Verification Checklist

Before publishing this doc, confirm these against the source:

1. Exact constructor and lifecycle method names on `BaseStage` / the ES2 stage variant.
2. Package path and public fields of `RenderStats`.
3. How `ShaderEffect` is attached to display objects.
4. Skeletal API: `AniFile` / `AniSkeleton` method names, supported formats, texture resolution.
5. UI: constraint types, touch dispatch, `UIManager` attachment requirements.
6. Loader class names, callbacks, caching, and disposal.
7. Pathfinding grid API and path result type.
8. Box2D plugin package path and bridge class.
9. Bitmap text object class and font descriptor format.
10. Whether alpha/transform inheritance in containers matches the described behavior.