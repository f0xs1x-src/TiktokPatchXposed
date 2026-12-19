package io.github.f0xs1x.tiktokpatch;

import android.os.SystemClock;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * TikTok's speed popups ("2x" while holding the edge, or after picking a speed in the menu) do
 * not always show the speed that was really applied. When the module sets a speed, it arms this
 * for a few seconds; short texts of the form "<number>x" set during that window are rewritten
 * to the real speed. Everything else is left alone, and the hooks do nothing while disarmed.
 */
final class SpeedLabel {
    private static final long WINDOW_MS = 4000L;
    private static final Pattern TOKEN = Pattern.compile("\\d+(?:[.,]\\d+)?\\s*[\u00d7xX]");
    private static volatile float armedSpeed;
    private static volatile long armedUntil;
    private static boolean installed;

    private SpeedLabel() { }

    static void arm(float speed) {
        if (!Float.isFinite(speed) || speed <= 0f) return;
        armedSpeed = speed;
        armedUntil = SystemClock.uptimeMillis() + WINDOW_MS;
    }

    static synchronized void install() {
        if (installed) return;
        installed = true;
        Hooks.Hook rewrite = new Hooks.Hook() {
            @Override protected void before(Hooks.Call call) {
                if (SystemClock.uptimeMillis() > armedUntil) return;
                for (int i = 0; i < call.args.length; i++) {
                    if (call.args[i] instanceof CharSequence) {
                        CharSequence fixed = fix((CharSequence) call.args[i]);
                        if (fixed != null) call.args[i] = fixed;
                        return;
                    }
                }
            }
        };
        int hooked = Hooks.hookAll(TextView.class, "setText", rewrite);
        hooked += Hooks.hookAll(Toast.class, "makeText", rewrite);
        hooked += Hooks.hookAll(Toast.class, "setText", rewrite);
        RuntimeLog.log("speed label: " + hooked + " hooks");
    }

    /** Returns the corrected text, or null when {@code text} is not a short speed label. */
    static CharSequence fix(CharSequence text) {
        if (text == null || text.length() == 0 || text.length() > 24) return null;
        String original = text.toString();
        Matcher match = TOKEN.matcher(original);
        if (!match.find()) return null;
        String label = SpeedInput.label(armedSpeed, Locale.getDefault());
        String fixed = original.substring(0, match.start()) + label + original.substring(match.end());
        return fixed.equals(original) ? null : fixed;
    }
}
