package me.aap.fermata.auto;

import android.app.Application;
import android.app.Instrumentation;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.ResultReceiver;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.graphics.Rect;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

import static de.robv.android.xposed.XposedHelpers.findAndHookMethod;

/** Loaded into Gearhead by Xposed. Keep all host mutations on its UI thread. */
final class RailHook {
	private static final Handler main = new Handler(Looper.getMainLooper());
	private static final RailLayout layout = new RailLayout();
	private static final Runnable expired = () -> update(null, false, false, false, false);
	private static ProjectionRegions regions;

	private static void update(ResultReceiver receiver, boolean collapsed, boolean fully, boolean square, boolean inAppControl) {
		layout.update(inAppControl ? null : receiver, collapsed);
		if (regions != null) regions.setAppearance(receiver != null && collapsed, fully, square);
	}

	static void install() {
		findAndHookMethod(Instrumentation.class, "callApplicationOnCreate", Application.class, new XC_MethodHook() {
			@Override
			protected void beforeHookedMethod(MethodHookParam param) {
				Context app = (Application) param.args[0];
				if (!RailSession.HOST.equals(app.getPackageName())) return;
				try {
					int version = app.getPackageManager().getPackageInfo(app.getPackageName(), 0).versionCode;
					regions = ProjectionRegions.forHost(app.getClassLoader(), version);
					if (regions == null) return;
					var controller = regions;
					XposedBridge.hookMethod(controller.cornerRadius, new XC_MethodHook() {
						@Override
						protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
							if (controller.squareWindow(param.thisObject, param.args[0])) param.setResult(0);
						}
					});
					XposedBridge.hookMethod(controller.rebuild, new XC_MethodHook() {
						@Override
						protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
							controller.beforeRebuild(param.thisObject, (Rect) param.args[0]);
						}
					});
					XposedBridge.hookMethod(controller.disconnect, new XC_MethodHook() {
						@Override
						protected void beforeHookedMethod(MethodHookParam param) {
							controller.disconnected(param.thisObject);
						}
					});
				} catch (Exception | LinkageError err) {
					XposedBridge.log(err);
					return;
				}
				var receiver = new BroadcastReceiver() {
					@Override
					public void onReceive(Context ctx, Intent intent) {
						ResultReceiver toggle = intent.getParcelableExtra("toggle");
						main.removeCallbacks(expired);
						boolean square = intent.getBooleanExtra("square", false);
						update(toggle, intent.getBooleanExtra("collapsed", false),
								intent.getBooleanExtra("hideCompletely", false), square, intent.getBooleanExtra("inAppControl", false));
						if (toggle != null) toggle.send(RailSession.HOST_READY, null);
						if (toggle != null || square) main.postDelayed(expired, 10000);
					}
				};
				var filter = new IntentFilter(RailSession.ACTION);
				if (Build.VERSION.SDK_INT >= 33)
					app.registerReceiver(receiver, filter, RailSession.PERMISSION, main, Context.RECEIVER_EXPORTED);
				else {
					// Older Android versions use the sender signature permission for cross-app delivery.
					//noinspection UnspecifiedRegisterReceiverFlag
					app.registerReceiver(receiver, filter, RailSession.PERMISSION, main);
				}
			}
		});
		findAndHookMethod(LayoutInflater.class, "inflate", int.class, ViewGroup.class, boolean.class,
				new XC_MethodHook() {
			@Override
			protected void afterHookedMethod(MethodHookParam param) {
				if (param.hasThrowable() || !(param.getResult() instanceof View result)) return;
				try {
					var resources = result.getResources();
					int id = (int) param.args[0];
					if (!RailSession.HOST.equals(resources.getResourcePackageName(id))) return;
					String name = resources.getResourceEntryName(id);
					boolean panel = name.equals("gh_coolwalk_facet_bar") || name.equals("gh_coolwalk_facet_bar_rhd")
							|| name.equals("gh_coolwalk_vertical_facet_bar");
					if (!panel) return;
					View root = result;
					if ((boolean) param.args[2] && result == param.args[1] && result instanceof ViewGroup parent
							&& parent.getChildCount() != 0) root = parent.getChildAt(parent.getChildCount() - 1);
					View target = root;
					Runnable track = () -> {
						if (target instanceof FrameLayout frame) layout.panel(frame, name.contains("vertical"));
					};
					if (Looper.myLooper() == main.getLooper()) track.run();
					else main.post(track);
				} catch (RuntimeException err) {
					XposedBridge.log(err);
				}
			}
		});
	}
}
