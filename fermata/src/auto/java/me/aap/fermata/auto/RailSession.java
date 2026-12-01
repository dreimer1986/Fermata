package me.aap.fermata.auto;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ResultReceiver;

import androidx.annotation.NonNull;
import androidx.car.app.Screen;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import java.util.HashSet;
import java.util.Set;

import me.aap.fermata.BuildConfig;
import me.aap.fermata.FermataApplication;
import me.aap.fermata.ui.activity.MainActivityPrefs;

/** Only foreground car screens can enable the host's temporary rail control. */
final class RailSession {
	static final String ACTION = BuildConfig.APPLICATION_ID + ".RAIL_SESSION";
	static final String PERMISSION = BuildConfig.APPLICATION_ID + ".permission.RAIL_SESSION";
	static final String HOST = "com.google.android.projection.gearhead";
	private static final Handler main = new Handler(Looper.getMainLooper());
	private static final Set<Object> screens = new HashSet<>();
	private static ResultReceiver toggle;
	private static boolean collapsed;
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
		if (!active) {
			collapsed = false;
			toggle = null;
		} else if (toggle == null) {
			toggle = new ResultReceiver(main) {
				@Override
				protected void onReceiveResult(int result, Bundle unused) {
					if (toggle != this) return;
					collapsed = result == 1;
					publish();
				}
			};
		}
		FermataApplication.get().sendBroadcast(new Intent(ACTION).setPackage(HOST)
				.putExtra("toggle", toggle).putExtra("collapsed", collapsed));
		if (!screens.isEmpty()) main.postDelayed(heartbeat, 4000);
	}
}
