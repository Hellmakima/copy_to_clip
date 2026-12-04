# copy_to_clip

Headless Android app. It has no launcher icon. It only shows up in another
app's "Open with" / share sheet for images. It copies the image to the
system clipboard.

```sh
./build.sh
```

Install:

```sh
cp build/copy_to_clip.apk /storage/emulated/0/Download/copy_to_clip.apk
termux-open --view --content-type application/vnd.android.package-archive \
  /storage/emulated/0/Download/copy_to_clip.apk
```

How it works:

- `CopyActivity` receives `ACTION_SEND`, `ACTION_SEND_MULTIPLE` or
  `ACTION_VIEW` with `image/*`.
- It copies the bytes to `getCacheDir()/clip/`, then sets a
  `ClipData.newUri()` clip. The URI points at `ImageProvider`.
- `ImageProvider` is an unexported, grant-URI-permission content provider.
  The clipboard service grants the pasting app temporary read access.
- Theme is translucent and the activity finishes immediately after copying,
  so nothing is drawn.

Built like `~/late`: javac + d8 + aapt2 + zipalign + apksigner, no Gradle.
