package rs.etf.vd263337m.gear_hub_mobile.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.IOException;
import java.io.InputStream;

/**
 * Pomoćna klasa za učitavanje fotografija iz assets/ foldera sa keširanjem u memoriji.
 */
public final class AssetImageLoader {

    private static final int CACHE_MAX_BYTES = 8 * 1024 * 1024;
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(CACHE_MAX_BYTES) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private AssetImageLoader() {
    }

    public static void loadInto(Context context, String rawPath, ImageView imageView) {
        if (context == null || imageView == null) return;
        Bitmap bmp = loadBitmap(context.getApplicationContext(), rawPath);
        if (bmp != null) {
            imageView.setImageBitmap(bmp);
        } else {
            imageView.setImageDrawable(null);
        }
    }

    public static Bitmap loadBitmap(Context context, String rawPath) {
        if (context == null || rawPath == null || rawPath.trim().isEmpty()) {
            return null;
        }
        String normalized = normalizeAssetPath(rawPath);
        Bitmap cached = CACHE.get(normalized);
        if (cached != null) {
            return cached;
        }

        try (InputStream is = context.getAssets().open(normalized)) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap decoded = BitmapFactory.decodeStream(is, null, opts);
            if (decoded != null) {
                CACHE.put(normalized, decoded);
            }
            return decoded;
        } catch (IOException e) {
            return null;
        }
    }

    private static String normalizeAssetPath(String rawPath) {
        String p = rawPath.trim();
        while (p.startsWith("/")) {
            p = p.substring(1);
        }
        if (p.startsWith("assets/")) {
            p = p.substring("assets/".length());
        }
        return p;
    }
}
