package me.aap.fermata.auto;

import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/** Owns only the primary GhFacetBar window on AA 18.3.164844. */
final class FacetBarWindow {
	private final Handler main = new Handler(Looper.getMainLooper());
	private final ProjectionRegions regions;
	private final Field window;
	private final Method close, show;
	private Object controller;
	private boolean requested, closedByUs, changing;
	private final Runnable retry = this::apply;

	private FacetBarWindow(ProjectionRegions regions, Class<?> type) throws ReflectiveOperationException {
		this.regions = regions;
		window = type.getField("b");
		close = type.getMethod("d");
		show = type.getMethod("k");
	}

	static FacetBarWindow install(ClassLoader loader, ProjectionRegions regions) {
		try {
			Class<?> type = loader.loadClass("ouo");
			var bar = new FacetBarWindow(regions, type);
			Method create = type.getDeclaredMethod("m", boolean.class, boolean.class, boolean.class, loader.loadClass("sec"));
			Method bounds = loader.loadClass("peo").getMethod("i", loader.loadClass("pen"));
			XposedBridge.hookMethod(bounds, new XC_MethodHook() {
				@Override protected void afterHookedMethod(MethodHookParam p) {
					if (!p.hasThrowable()) regions.includeRailPixel(p.thisObject, p.args[0], (Rect) p.getResult());
				}
			});
			XposedBridge.hookMethod(bar.close, new XC_MethodHook() {
				@Override protected void afterHookedMethod(MethodHookParam p) {
					// AA is ending this window's lifetime. Do not reopen an old session.
					if (bar.onMain() && !bar.changing && bar.controller == p.thisObject) bar.forget();
				}
			});
			XposedBridge.hookMethod(create, new XC_MethodHook() {
				@Override protected void beforeHookedMethod(MethodHookParam p) {
					if (bar.onMain() && bar.closedByUs && bar.requested && bar.controller == p.thisObject)
						p.setResult(null);
				}

				@Override protected void afterHookedMethod(MethodHookParam p) throws IllegalAccessException {
					if (!bar.onMain() || p.hasThrowable() || bar.window.get(p.thisObject) == null) return;
					bar.controller = p.thisObject;
					if (bar.requested) bar.main.post(bar.retry);
				}
			});
			return bar;
		} catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
			XposedBridge.log(e);
			return null;
		}
	}

	private boolean onMain() {
		return Looper.myLooper() == main.getLooper();
	}

	private void forget() {
		main.removeCallbacks(retry);
		controller = null;
		closedByUs = false;
		requested = false;
		regions.railWindowClosed(false);
	}

	void request(boolean hide) {
		requested = hide;
		apply();
	}

	private void apply() {
		main.removeCallbacks(retry);
		if (controller == null || changing || requested == closedByUs) return;
		changing = true;
		try {
			if (requested) {
				if (window.get(controller) == null) return;
				close.invoke(controller);
				closedByUs = window.get(controller) == null;
			} else {
				if (window.get(controller) == null) show.invoke(controller);
				closedByUs = window.get(controller) == null;
			}
			regions.railWindowClosed(closedByUs);
			Log.i("FermataRail", "GhFacetBar window closed=" + closedByUs);
		} catch (ReflectiveOperationException | RuntimeException e) {
			Log.w("FermataRail", "Unable to change GhFacetBar window", e);
		} finally {
			changing = false;
			if (!requested && closedByUs) main.postDelayed(retry, 1000);
		}
	}
}
