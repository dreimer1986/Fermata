package me.aap.fermata.auto;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.ResultReceiver;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.util.Locale;
import java.util.WeakHashMap;

/** The visible controls and the rectangles AA reserves for them are separate layouts. */
final class RailLayout {
	private static final String HANDLE = "me.aap.fermata.RAIL_HANDLE";
	private final WeakHashMap<FrameLayout, Boolean> panels = new WeakHashMap<>();
	private final WeakHashMap<View, Integer> sizes = new WeakHashMap<>();
	private final WeakHashMap<View, Integer> visibility = new WeakHashMap<>();
	private ResultReceiver toggle;
	private boolean collapsed;

	void panel(FrameLayout root, boolean vertical) {
		panels.put(root, vertical);
		drawPanel(root, vertical);
	}

	void model(View root) {
		trackSize(named(root, "rail_spacer"));
		trackSize(named(root, "rail"));
	}

	private void trackSize(View view) {
		if (view == null || sizes.containsKey(view)) return;
		var lp = view.getLayoutParams();
		if (lp == null) return;
		// In the AA constraint models exactly one axis has a fixed thickness.
		// Store width as positive and height as negative. Leave match-constraint axes alone.
		if (lp.width > 0 && lp.height <= 0) sizes.put(view, lp.width);
		else if (lp.height > 0 && lp.width <= 0) sizes.put(view, -lp.height);
		else return;
		if (collapsed) resize(view, sizes.get(view));
	}

	void update(ResultReceiver receiver, boolean hide) {
		boolean changed = (toggle == null) != (receiver == null) || collapsed != (receiver != null && hide);
		toggle = receiver;
		collapsed = receiver != null && hide;
		if (!changed) return;
		for (var entry : sizes.entrySet()) resize(entry.getKey(), entry.getValue());
		for (var entry : panels.entrySet()) drawPanel(entry.getKey(), entry.getValue());
	}

	private void resize(View v, int original) {
		int size = collapsed ? Math.min(Math.abs(original), dp(v, 20)) : Math.abs(original);
		var lp = v.getLayoutParams();
		if (original > 0) {
			if (lp.width == size) return;
			lp.width = size;
		} else {
			if (lp.height == size) return;
			lp.height = size;
		}
		v.setLayoutParams(lp);
	}

	private void drawPanel(FrameLayout root, boolean vertical) {
		View controls = named(root, "rail");
		if (controls == null || controls == root) return;
		TextView grip = root.findViewWithTag(HANDLE);
		if (collapsed) {
			if (!visibility.containsKey(controls)) visibility.put(controls, controls.getVisibility());
			controls.setVisibility(View.INVISIBLE);
		} else {
			Integer previous = visibility.remove(controls);
			if (previous != null) controls.setVisibility(previous);
		}
		if (toggle == null) {
			if (grip != null) root.removeView(grip);
			return;
		}
		if (grip == null) {
			grip = new TextView(root.getContext());
			grip.setTag(HANDLE);
			grip.setFocusable(true);
			grip.setGravity(Gravity.CENTER);
			grip.setTextSize(15);
			grip.setTextColor(Color.WHITE);
			var bg = new GradientDrawable();
			bg.setColor(0xff30445a);
			bg.setCornerRadius(dp(root, 9));
			grip.setBackground(bg);
			grip.setOnClickListener(v -> {
				if (toggle != null) toggle.send(collapsed ? 0 : 1, null);
			});
			root.addView(grip);
		}
		int thickness = dp(root, 20), length = dp(root, collapsed ? 56 : 32);
		boolean german = Locale.getDefault().getLanguage().equals("de");
		grip.setContentDescription(collapsed ? (german ? "AA-Leiste einblenden" : "Show AA bar")
				: (german ? "AA-Leiste einklappen" : "Collapse AA bar"));
		grip.setText(collapsed ? "+" : "−");
		grip.setLayoutParams(new FrameLayout.LayoutParams(vertical ? thickness : length,
				vertical ? length : thickness, collapsed ? Gravity.CENTER : Gravity.BOTTOM | Gravity.END));
	}

	private static int dp(View v, int value) {
		return Math.round(v.getResources().getDisplayMetrics().density * value);
	}

	private static View named(View root, String name) {
		var res = root.getResources();
		int id = res.getIdentifier(name, "id", root.getContext().getPackageName());
		return id == 0 ? null : root.findViewById(id);
	}
}
