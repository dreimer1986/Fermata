package me.aap.fermata.auto;

import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;

/** AA measures its display model off-window, then snapshots the results for projection. */
final class ProjectionRegions {
	final Method rebuild, disconnect, cornerRadius;
	private final Set<Object> appWindows;
	private boolean hideCompletely, square;
	synchronized boolean squareWindow(Object host, Object window) throws IllegalAccessException {
		return square && primary.equals(displayId.get(host)) && appWindows.contains(window);
	}
	private final Method requestRelayout;
	private final Field root, displayId;
	private final Object primary;
	private final WeakHashMap<View, Integer> thickness = new WeakHashMap<>();
	private WeakReference<Object> owner = new WeakReference<>(null);
	private Rect insets;
	private WeakReference<View> unpaddedMap = new WeakReference<>(null);
	private WeakReference<ViewGroup> modelView = new WeakReference<>(null);
	private final Rect mapPadding = new Rect();
	private Handler handler;
	private boolean collapsed, railWindowClosed;
	private int revision;

	static ProjectionRegions forHost(ClassLoader loader, int version) throws ReflectiveOperationException {
		return switch (version) {
			case 177663684 -> new ProjectionRegions(loader.loadClass("nxj"), loader.loadClass("nxi"), "z", "L", "dz");
			case 182664604 -> new ProjectionRegions(loader.loadClass("owh"), loader.loadClass("owg"), "A", "N", "dz");
			case 183164844 -> new ProjectionRegions(loader.loadClass("peo"), loader.loadClass("pen"), "B", "O", "dw");
			default -> null;
		};
	}

	ProjectionRegions(Class<?> type, Class<?> window, String collect, String notify, String onDisconnect) throws ReflectiveOperationException {
		cornerRadius = type.getMethod("e", window);
		appWindows = new HashSet<>();
		// Activity, immersive, map, map compat and activity compat in the supported layouts.
		for (String field : new String[]{"a", "d", "s", "t", "u"}) appWindows.add(window.getField(field).get(null));
		root = type.getField("n");
		displayId = type.getField("o");
		primary = displayId.getType().getField("a").get(null);
		rebuild = type.getMethod(collect, Rect.class);
		requestRelayout = type.getMethod(notify);
		disconnect = type.getMethod(onDisconnect);
	}

	synchronized void beforeRebuild(Object next, Rect currentInsets) throws IllegalAccessException {
		Looper looper = Looper.myLooper();
		if (!primary.equals(displayId.get(next))) return;
		if (looper == null) looper = Looper.getMainLooper();
		var model = (ViewGroup) root.get(next);
		if (model == null || model.getWidth() == 0 || model.getHeight() == 0) return;
		if (owner.get() != next || handler.getLooper() != looper) {
			owner = new WeakReference<>(next);
			handler = new Handler(looper);
		}
		if (modelView.get() != model) modelView = new WeakReference<>(model);
		insets = new Rect(currentInsets);
		apply(model);
	}

	/** Resize fixed axes only. Adjacent match-constraint regions expand in the same pass. */
	private void apply(ViewGroup model) {
		boolean changed = resize(model, "rail_spacer");
		changed |= resize(model, "rail");
		changed |= updateMapPadding(model);
		if (!changed) return;
		int w = model.getWidth(), h = model.getHeight();
		model.forceLayout();
		model.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
				View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
		model.layout(0, 0, w, h);
	}

	// AA records this view's padding as the map window's decoration insets.
	// Keep the host's content/cutout insets and all dashboard controls intact.
	private boolean updateMapPadding(ViewGroup model) {
		int id = model.getResources().getIdentifier("map", "id", RailSession.HOST);
		View map = id == 0 ? null : model.findViewById(id);
		View previous = unpaddedMap.get();
		boolean removing = collapsed && hideCompletely && map != null;
		boolean restored = false;
		if (previous != null && (!removing || previous != map)) {
			restoreMapPadding();
			restored = previous == map;
		}
		if (!removing || (map.getPaddingLeft() | map.getPaddingTop() |
				map.getPaddingRight() | map.getPaddingBottom()) == 0) return restored;
		mapPadding.set(map.getPaddingLeft(), map.getPaddingTop(), map.getPaddingRight(), map.getPaddingBottom());
		unpaddedMap = new WeakReference<>(map);
		map.setPadding(0, 0, 0, 0);
		return true;
	}

	private void restoreMapPadding() {
		View map = unpaddedMap.get();
		if (map != null) map.setPadding(mapPadding.left, mapPadding.top, mapPadding.right, mapPadding.bottom);
		unpaddedMap.clear();
	}

	private boolean resize(ViewGroup model, String name) {
		int id = model.getResources().getIdentifier(name, "id", RailSession.HOST);
		View v = id == 0 ? null : model.findViewById(id);
		if (v == null) return false;
		var lp = v.getLayoutParams();
		Integer original = thickness.get(v);
		if (original == null) {
			if (!collapsed) return false;
			if (lp.width > 0 && lp.height <= 0) original = lp.width;
			else if (lp.height > 0 && lp.width <= 0) original = -lp.height;
			else return false;
			thickness.put(v, original);
		}
		int grip = Math.round(model.getResources().getDisplayMetrics().density * 20);
		// The AA projection process rejects a window with zero width or height.
		int target = collapsed ? (hideCompletely ? 1 : Math.min(grip, Math.abs(original))) : Math.abs(original);
		if (!collapsed) thickness.remove(v);
		if (original > 0) {
			if (lp.width == target) return false;
			lp.width = target;
		} else {
			if (lp.height == target) return false;
			lp.height = target;
		}
		v.setLayoutParams(lp);
		return true;
	}

	synchronized void setAppearance(boolean hide, boolean fully, boolean squared) {
		if (collapsed == hide && hideCompletely == fully && square == squared) return;
		hideCompletely = fully;
		square = squared;
		collapsed = hide;
		requestRefresh();
	}

	// Keep the region entry valid for AA's window-manager lookups. Only the
	// closed rail's last pixel is available, and only to a full-size app region.
	synchronized void includeRailPixel(Object host, Object window, Rect bounds) {
		if (!railWindowClosed || !collapsed || !hideCompletely || host != owner.get()
				|| bounds == null || !appWindows.contains(window)) return;
		var model = modelView.get();
		if (model == null || insets == null) return;
		int l = insets.left, t = insets.top;
		int r = model.getWidth() - insets.right, b = model.getHeight() - insets.bottom;
		if (bounds.top == t && bounds.bottom == b) {
			if (bounds.left == l + 1 && bounds.right == r) bounds.left = l;
			else if (bounds.left == l && bounds.right == r - 1) bounds.right = r;
		} else if (bounds.left == l && bounds.right == r) {
			if (bounds.top == t + 1 && bounds.bottom == b) bounds.top = t;
			else if (bounds.top == t && bounds.bottom == b - 1) bounds.bottom = b;
		}
	}

	synchronized void railWindowClosed(boolean closed) {
		if (railWindowClosed == closed) return;
		railWindowClosed = closed;
		requestRefresh();
	}

	private void requestRefresh() {
		Object current = owner.get();
		int expected = ++revision;
		if (current != null) handler.post(() -> refresh(current, expected));
	}

	private void refresh(Object current, int expected) {
		Rect snapshot;
		boolean hide;
		synchronized (this) {
			if (current != owner.get() || revision != expected) return;
			snapshot = new Rect(insets);
			hide = collapsed;
		}
		try {
			// The collection hook first remeasures the live model. Then AA reads the
			// new bounds into its cache and asks the projection service to relayout.
			rebuild.invoke(current, snapshot);
			requestRelayout.invoke(current);
			Log.i("FermataRail", "Requested projection relayout, collapsed=" + hide);
		} catch (ReflectiveOperationException | RuntimeException err) {
			Log.w("FermataRail", "Could not refresh projection bounds", err);
		}
	}

	synchronized void disconnected(Object current) {
		if (owner.get() != current) return;
		owner.clear();
		modelView.clear();
		railWindowClosed = false;
		handler = null;
		insets = null;
		restoreMapPadding();
		thickness.clear();
	}
}
