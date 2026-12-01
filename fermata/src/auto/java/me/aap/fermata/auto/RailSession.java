package me.aap.fermata.auto;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ResultReceiver;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.car.app.Screen;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import java.util.HashSet;
import java.util.Set;

import me.aap.fermata.BuildConfig;
import me.aap.fermata.FermataApplication;
import me.aap.fermata.ui.activity.MainActivityPrefs;
import me.aap.utils.log.Log;

/** Only foreground car screens can enable the host's temporary rail control. */
final class RailSession {
	static final String ACTION = BuildConfig.APPLICATION_ID + ".RAIL_SESSION";
	static final String PERMISSION = BuildConfig.APPLICATION_ID + ".permission.RAIL_SESSION";
	static final String HOST = "com.google.android.projection.gearhead";
	private static final Handler main = new Handler(Looper.getMainLooper());
	private static final Set<Object> screens = new HashSet<>();
	private static ResultReceiver toggle;
	private static boolean collapsed;
	// AA can pause and recreate the projection screen while applying the resized bounds.
	private static final long RELAYOUT_GRACE_MS = 2500;
	private static long relayoutUntil;
	private static final Runnable heartbeat = RailSession::publish;

	static void observe(Screen screen) {
		screen.getLifecycle().addObserver(new DefaultLifecycleObserver() {
			@Override
			public void onResume(@NonNull LifecycleOwner owner) {
				visible(screen, true);
			}

			@Override
			public void onPause(@NonNull LifecycleOwner owner) {
				visible(screen, false);
			}
		});
	}

	static void visible(Object screen, boolean visible) {
		if (!(visible ? screens.add(screen) : screens.remove(screen))) return;
		publish();
	}

	private static void publish() {
		main.removeCallbacks(heartbeat);
		boolean active = !screens.isEmpty() && MainActivityPrefs.get().getBooleanPref(MainActivityPrefs.AA_RAIL_HANDLE);
		if (screens.isEmpty() && collapsed && SystemClock.uptimeMillis() < relayoutUntil) {
			Log.i("AA rail: waiting for screen after relayout");
			main.postAtTime(heartbeat, relayoutUntil);
			return;
		}
		if (!active) {
			if (collapsed) Log.i("AA rail: restoring on session exit");
			relayoutUntil = 0;
			collapsed = false;
			toggle = null;
		} else if (toggle == null) {
			toggle = new ResultReceiver(main) {
				@Override
				protected void onReceiveResult(int result, Bundle unused) {
					if (toggle != this) return;
					collapsed = result == 1;
					relayoutUntil = collapsed ? SystemClock.uptimeMillis() + RELAYOUT_GRACE_MS : 0;
					Log.i("AA rail: requested collapsed=", collapsed);
					publish();
				}
			};
		}
		FermataApplication.get().sendBroadcast(new Intent(ACTION).setPackage(HOST)
				.putExtra("toggle", toggle).putExtra("collapsed", collapsed));
		if (!screens.isEmpty()) main.postDelayed(heartbeat, 4000);
	}
}
