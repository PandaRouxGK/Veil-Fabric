# Opening the Veil editor without a keyboard

The editor opens with the `key.veil.editor` key mapping (F6 by default). Automated
checks often cannot send a key press to the game window, so Veil has a second
entry point that calls the same `EditorManager.toggle()` method as the key bind,
then opens the first inspector with the same `EditorManager.show(...)` call as
its menu bar item.

## System property

```
-Dveil.editor.open=true
```

At the first ImGui frame after the client starts, where the editor font exists,
Veil logs `Opening the Veil editor from -Dveil.editor.open` and toggles the editor
exactly once. On the next ImGui frame, once the inspector registry is filled, it
opens the first enabled inspector and logs
`Opened the first Veil inspector from -Dveil.editor.open`.

The property is off by default; normal players never hit this path.

## Example

```
java -Dveil.editor.open=true ... net.fabricmc.loader.impl.launch.knot.KnotClient ...
```

The flag is read once per game start. Restart the client to open the editor again.

## Captures taken with this flag

- `26.4Fabric/captures/veil-ui.png`: editor menu bar and the Device Info window.
- `26.4Fabric/captures/veil-post-blur.png`: a resource-pack post pipeline
  (`veilport:test/blur`, two `veil:core/blur` stages) added at runtime with
  `/veil post_processing add VeilTest veilport:test/blur`. The world is blurred,
  the editor and HUD stay sharp.
