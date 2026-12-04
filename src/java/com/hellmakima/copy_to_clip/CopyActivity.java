package com.hellmakima.copy_to_clip;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.MimeTypeMap;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * Headless receiver: copies the incoming image into our cache, then puts a
 * content:// URI pointing at it on the clipboard.
 */
public class CopyActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final Uri source = source_uri(getIntent());
        if (source == null) {
            Toast.makeText(this, "No image received", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        final String mime = mime_of(getIntent(), source);

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final File copied = copy_to_cache(source, mime);
                    final Uri out = ImageProvider.uri_for(copied);
                    final ClipData clip = ClipData.newUri(getContentResolver(), "image", out);
                    final ClipboardManager clipboard =
                            (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            clipboard.setPrimaryClip(clip);
                            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                                Toast.makeText(CopyActivity.this, "Image copied",
                                        Toast.LENGTH_SHORT).show();
                            }
                            finish();
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(CopyActivity.this,
                                    "Copy failed: " + e.getMessage(),
                                    Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    });
                }
            }
        }).start();
    }

    private Uri source_uri(Intent intent) {
        String action = intent.getAction();

        if (Intent.ACTION_SEND.equals(action)) {
            return (Uri) intent.getParcelableExtra(Intent.EXTRA_STREAM);
        }

        if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            List<Uri> list = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            return list != null && !list.isEmpty() ? list.get(0) : null;
        }

        return intent.getData();
    }

    private String mime_of(Intent intent, Uri source) {
        String mime = getContentResolver().getType(source);
        if (mime == null || "image/*".equals(mime)) {
            mime = intent.getType();
        }
        if (mime == null || !mime.startsWith("image/")) {
            mime = "image/jpeg";
        }
        return mime;
    }

    private File copy_to_cache(Uri source, String mime) throws Exception {
        File dir = ImageProvider.dir(this);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new Exception("cannot create cache dir");
        }

        File[] old = dir.listFiles();
        if (old != null) {
            for (File f : old) {
                f.delete();
            }
        }

        String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
        if (ext == null) {
            ext = "jpg";
        }

        File file = new File(dir, "image_" + System.currentTimeMillis() + "." + ext);

        InputStream in = null;
        OutputStream out = null;
        try {
            in = getContentResolver().openInputStream(source);
            if (in == null) {
                throw new Exception("cannot read image");
            }
            out = new FileOutputStream(file);
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            out.flush();
        } finally {
            if (in != null) {
                in.close();
            }
            if (out != null) {
                out.close();
            }
        }

        return file;
    }
}
