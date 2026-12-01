package me.aap.fermata.auto;

import android.content.Context;
import android.content.ComponentName;

import me.aap.fermata.BuildConfig;
import android.content.pm.PackageManager;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.os.Binder;
import android.view.Surface;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

// Instantiated only by the user-authorized Shizuku process. No display ID, package name
// or command is accepted from the car host.
public final class HomeAssistantDisplay extends IHomeAssistantDisplay.Stub {
	private static final int TRUSTED_DISPLAY = 1 << 10;
	private static final int DESTROY_CONTENT_ON_REMOVAL = 1 << 8;
	private final Context shell;
	private VirtualDisplay display;
	private Surface output;
	private int width, height;

	public HomeAssistantDisplay(Context context) throws PackageManager.NameNotFoundException {
		shell = context.createPackageContext("com.android.shell", 0);
	}

	@Override
	public synchronized int attach(Surface next, int w, int h, int dpi) {
		long token = Binder.clearCallingIdentity();
		try {
			if (next == null || !next.isValid() || w <= 0 || h <= 0 || dpi <= 0)
				throw new IllegalArgumentException("Invalid desktop surface");
			if (display == null) {
				int flags = DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC |
						DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY |
						DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION | TRUSTED_DISPLAY | DESTROY_CONTENT_ON_REMOVAL;
				display = shell.getSystemService(DisplayManager.class)
						.createVirtualDisplay("Fermata Desktop", w, h, dpi, next, flags);
				if (display == null) throw new IllegalStateException("No desktop display");
				showLauncher();
			} else {
				display.resize(w, h, dpi);
				display.setSurface(next);
			}
			if (output != null) output.release();
			output = next;
			width = w;
			height = h;
			return display.getDisplay().getDisplayId();
		} catch (RuntimeException ex) {
			close();
			throw ex;
		} finally {
			if (next != null && next != output) next.release();
			Binder.restoreCallingIdentity(token);
		}
	}

	@Override
	public synchronized void showLauncher() {
		if (display == null) return;
		var target = new ComponentName(BuildConfig.APPLICATION_ID, DesktopLauncherActivity.class.getName());
		command("/system/bin/am", "start", "--user", "current", "--display", id(),
				"-a", "android.intent.action.MAIN", "-c", "android.intent.category.LAUNCHER", "-n", target.flattenToString());
	}

	@Override
	public synchronized void scroll(float anchorX, float dx, float dy) {
		if (display == null || width < 3 || height < 3) return;
		float x = anchorX < 0 ? width / 2f : Math.max(1, Math.min(width - 2, anchorX));
		float y = height / 2f;
		float endX = Math.max(1, Math.min(width - 2, x - dx));
		float endY = Math.max(1, Math.min(height - 2, y - dy));
		command("/system/bin/input", "touchscreen", "-d", id(), "swipe", Float.toString(x),
				Float.toString(y), Float.toString(endX), Float.toString(endY), "200");
	}

	private String id() {
		int id = display.getDisplay().getDisplayId();
		if (id <= 0) throw new IllegalStateException("Invalid desktop display ID");
		return Integer.toString(id);
	}

	@Override
	public synchronized void tap(float x, float y) {
		if (display != null && x >= 0 && x < width && y >= 0 && y < height)
			command("/system/bin/input", "touchscreen", "-d", id(), "tap", Float.toString(x), Float.toString(y));
	}

	@Override
	public synchronized void back() {
		if (display != null) command("/system/bin/input", "-d", id(), "keyevent", "KEYCODE_BACK");
	}

	private static void command(String... args) {
		try {
			Process proc = new ProcessBuilder(args).redirectErrorStream(true).start();
			StringBuilder out = new StringBuilder();
			try (var reader = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
				String line;
				while ((line = reader.readLine()) != null) out.append(line).append('\n');
			}
			if (proc.waitFor() != 0 || out.indexOf("Error") >= 0 || out.indexOf("Exception") >= 0)
				throw new IllegalStateException(out.toString());
		} catch (IOException ex) {
			throw new IllegalStateException(ex);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(ex);
		}
	}

	@Override
	public synchronized void close() {
		if (display != null) display.release();
		if (output != null) output.release();
		display = null;
		output = null;
	}

	@Override
	public void destroy() {
		close();
		System.exit(0);
	}
}
