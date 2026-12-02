package me.aap.fermata.auto;

import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.os.PowerManager;
import android.view.MotionEvent;


import androidx.annotation.NonNull;
import androidx.car.app.AppManager;
import androidx.car.app.CarAppService;
import androidx.car.app.CarContext;
import androidx.car.app.Screen;
import androidx.car.app.Session;
import androidx.car.app.SessionInfo;
import androidx.car.app.SurfaceCallback;
import androidx.car.app.SurfaceContainer;
import androidx.car.app.model.Action;
import androidx.car.app.model.ActionStrip;
import androidx.car.app.model.CarIcon;
import androidx.car.app.model.Template;
import androidx.car.app.navigation.model.NavigationTemplate;
import androidx.car.app.validation.HostValidator;
import androidx.core.graphics.drawable.IconCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import me.aap.fermata.R;
import me.aap.utils.log.Log;
import rikka.shizuku.Shizuku;

public final class DesktopService extends CarAppService {
	@NonNull
	@Override
	public HostValidator createHostValidator() {
		var builder = new HostValidator.Builder(this);
		String host = "com.google.android.projection.gearhead";
		try {
			var info = getPackageManager().getPackageInfo(host, PackageManager.GET_SIGNING_CERTIFICATES);
			for (var signature : info.signingInfo.getSigningCertificateHistory()) {
				var hash = MessageDigest.getInstance("SHA-256").digest(signature.toByteArray());
				var digest = new StringBuilder();
				for (byte b : hash) digest.append(String.format("%02x", b));
				builder.addAllowedHost(host, digest.toString());
			}
		} catch (PackageManager.NameNotFoundException | NoSuchAlgorithmException ex) {
			Log.w(ex, "Desktop host unavailable");
		}
		return builder.build();
	}

	@NonNull
	@Override
	public Session onCreateSession(@NonNull SessionInfo info) {
		return new Session() {
			@NonNull
			@Override
			public Screen onCreateScreen(@NonNull Intent intent) {
				return new DesktopScreen(getCarContext());
			}
		};
	}

	static final class DesktopScreen extends Screen implements DefaultLifecycleObserver, SurfaceCallback, ServiceConnection {
		private final ExecutorService calls = Executors.newSingleThreadExecutor();
		private final Handler main = new Handler(Looper.getMainLooper());
		private final Shizuku.UserServiceArgs args;
		private final Shizuku.OnBinderReceivedListener onBinder = this::authorize;
		private final Shizuku.OnRequestPermissionResultListener onPermission = (code, result) -> {
			if (code == 421 && result == PackageManager.PERMISSION_GRANTED) authorize();
		};
		private IDesktopDisplay remote;
		private SurfaceContainer pending;
		private boolean bound, closed, retryUsed, homePending;
		private final Runnable retryBinding = this::authorize;
		private float anchorX = -1, x, y;
		private int width, height;
		private boolean dragging;
		private PowerManager.WakeLock wakeLock;
		private final me.aap.fermata.MirrorBrightness brightness = new me.aap.fermata.MirrorBrightness();
		private final Runnable endScroll = () -> finishGesture(MotionEvent.ACTION_UP);
		private int message = R.string.desktop_start_shizuku;

		DesktopScreen(CarContext ctx) {
			super(ctx);
			RailSession.observe(this);
			args = new Shizuku.UserServiceArgs(new ComponentName(ctx, DesktopDisplay.class))
					.daemon(false).tag(UUID.randomUUID().toString()).processNameSuffix("desktop");
			getLifecycle().addObserver(this);
			ctx.getCarService(AppManager.class).setSurfaceCallback(this);
			Shizuku.addRequestPermissionResultListener(onPermission);
			Shizuku.addBinderReceivedListenerSticky(onBinder);
		}

		private void authorize() {
			if (closed || bound) return;
			try {
				if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
					setMessage(R.string.desktop_permission);
					Shizuku.requestPermission(421);
					return;
				}
				Shizuku.bindUserService(args, this);
				bound = true;
				setMessage(0);
			} catch (RuntimeException err) {
				fail(err);
			}
		}

		private void restartDisplay() {
			main.removeCallbacks(retryBinding);
			retryUsed = false;
			if (remote != null) setMessage(0);
			else authorize();
		}

		private void setMessage(int value) {
			if (closed || message == value) return;
			message = value;
			invalidate();
		}

		private void fail(Throwable err) {
			Log.e(err, "Fermata Desktop");
			setMessage(R.string.desktop_failed);
		}

		@Override
		public void onServiceConnected(ComponentName name, IBinder binder) {
			if (closed) return;
			remote = IDesktopDisplay.Stub.asInterface(binder);
			bound = true;
			setMessage(0);
			if (homePending) {
				homePending = false;
				input(IDesktopDisplay::showLauncher);
			}
			attachPending();
		}

		@Override
		public void onServiceDisconnected(ComponentName name) {
			if (closed) return;
			remote = null;
			if (bound) {
				bound = false;
				try {
					Shizuku.unbindUserService(args, this, false);
				} catch (RuntimeException ex) {
					Log.w(ex, "Shizuku disconnected during unbind");
				}
			}
			setMessage(R.string.desktop_failed);
			if (!retryUsed) {
				retryUsed = true;
				main.postDelayed(retryBinding, 500);
			}
		}

		@Override
		public void onSurfaceAvailable(@NonNull SurfaceContainer container) {
			if (closed) {
				release(container);
				return;
			}
			release(pending);
			pending = container;
			attachPending();
		}

		private void attachPending() {
			var service = remote;
			var container = pending;
			if (service == null || container == null) return;
			pending = null;
			width = container.getWidth();
			height = container.getHeight();
			calls.execute(() -> {
				try {
					var surface = container.getSurface();
					if (surface == null || !surface.isValid()) return;
					int id = service.attach(surface, container.getWidth(), container.getHeight(), container.getDpi());
					main.post(() -> {
						if (closed || remote != service) return;
						retryUsed = false;
						setMessage(0);
						keepDisplayOn();
					});
					Log.i("Fermata Desktop ", id, ": ", container.getWidth(), " x ", container.getHeight());
				} catch (RemoteException | RuntimeException ex) {
					main.post(() -> { if (!closed && remote == service) fail(ex); });
				} finally {
					release(container);
				}
			});
		}

		private static void release(SurfaceContainer container) {
			if (container != null && container.getSurface() != null) container.getSurface().release();
		}

		private void keepDisplayOn() {
			if (closed) return;
			brightness.dim(getCarContext());
			if (wakeLock != null) return;
			var power = getCarContext().getSystemService(PowerManager.class);
			wakeLock = power.newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK, "Fermata:Desktop");
			wakeLock.acquire();
		}

		@Override
		public void onClick(float px, float py) {
			anchorX = px;
			finishGesture(MotionEvent.ACTION_UP);
			input(service -> service.tap(px, py));
		}

		private void beginGesture(float px, float py) {
			x = px;
			y = py;
			dragging = true;
			input(service -> service.touch(MotionEvent.ACTION_DOWN, px, py));
		}

		private void move(float px, float py) {
			x = Math.max(0, Math.min(width - 1, px));
			y = Math.max(0, Math.min(height - 1, py));
			float nextX = x, nextY = y;
			input(service -> service.touch(MotionEvent.ACTION_MOVE, nextX, nextY));
		}

		private void finishGesture(int action) {
			main.removeCallbacks(endScroll);
			if (!dragging) return;
			dragging = false;
			float endX = x, endY = y;
			input(service -> service.touch(action, endX, endY));
		}

		@Override
		public void onScroll(float dx, float dy) {
			if (width <= 0 || height <= 0 || remote == null) return;
			if (!dragging) {
				beginGesture(anchorX < 0 ? width / 2f : anchorX, height / 2f);
				// Some hosts deliver an entire swipe in a single delta.
				if (Math.max(Math.abs(dx), Math.abs(dy)) > 32) {
					float midX = x - dx / 2, midY = y - dy / 2;
					move(midX, midY);
					dx /= 2;
					dy /= 2;
				}
			}
			move(x - dx, y - dy);
			main.removeCallbacks(endScroll);
			main.postDelayed(endScroll, 180);
		}

		private interface Input {
			void send(IDesktopDisplay service) throws RemoteException;
		}

		private void input(Input action) {
			var service = remote;
			if (closed || service == null) return;
			calls.execute(() -> {
				try {
					action.send(service);
				} catch (RemoteException | RuntimeException ex) {
					main.post(() -> { if (!closed && remote == service) fail(ex); });
				}
			});
		}

		private void detach(boolean ending) {
			finishGesture(MotionEvent.ACTION_CANCEL);
			width = height = 0;
			anchorX = -1;
			release(pending);
			pending = null;
			var service = remote;
			if (service != null) calls.execute(() -> {
				try {
					if (ending) service.close();
					else service.detachSurface();
				} catch (RemoteException ex) {
					Log.w(ex, "Desktop already disconnected");
				}
			});
		}

		@Override
		public void onSurfaceDestroyed(@NonNull SurfaceContainer container) {
			if (!closed) detach(false);
			release(container);
		}

		@Override
		public void onDestroy(@NonNull LifecycleOwner owner) {
			closed = true;
			main.removeCallbacks(retryBinding);
			Shizuku.removeBinderReceivedListener(onBinder);
			Shizuku.removeRequestPermissionResultListener(onPermission);
			getCarContext().getCarService(AppManager.class).setSurfaceCallback(null);
			detach(true);
			brightness.release(getCarContext());
			if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
			if (bound) calls.execute(() -> {
				try {
					Shizuku.unbindUserService(args, this, true);
				} catch (RuntimeException ex) {
					Log.w(ex, "Desktop disconnected during cleanup");
				}
			});
			calls.shutdown();
		}

		@NonNull
		@Override
		public Template onGetTemplate() {
			if (message != 0) {
				return RailSession.message(this, getCarContext().getString(message),
						(message == R.string.desktop_failed) ? this::restartDisplay : null);
			}
			var back = new Action.Builder().setIcon(new CarIcon.Builder(
					IconCompat.createWithResource(getCarContext(), R.drawable.car_control_back)).build())
					.setOnClickListener(() -> input(IDesktopDisplay::back)).build();
			var apps = new Action.Builder().setIcon(new CarIcon.Builder(
					IconCompat.createWithResource(getCarContext(), R.drawable.car_control_home)).build())
					.setOnClickListener(() -> {
						finishGesture(MotionEvent.ACTION_CANCEL);
						anchorX = -1;
						if (remote == null) homePending = true;
						else input(IDesktopDisplay::showLauncher);
					}).build();
			return new NavigationTemplate.Builder()
					.setActionStrip(RailSession.actions(this, new ActionStrip.Builder().addAction(back).addAction(apps)))
					.setMapActionStrip(new ActionStrip.Builder().addAction(Action.PAN).build()).build();
		}
	}
}
