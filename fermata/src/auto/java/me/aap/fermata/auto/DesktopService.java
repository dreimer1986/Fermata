package me.aap.fermata.auto;

import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.view.Surface;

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
import androidx.car.app.model.MessageTemplate;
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
		private IHomeAssistantDisplay remote;
		private SurfaceContainer pending;
		private boolean bound, closed;
		private float anchorX = -1, scrollX, scrollY;
		private final Runnable endScroll = () -> {
			float x = anchorX, dx = scrollX, dy = scrollY;
			scrollX = scrollY = 0;
			if (dx != 0 || dy != 0) input(service -> service.scroll(x, dx, dy));
		};
		private int message = R.string.desktop_start_shizuku;

		DesktopScreen(CarContext ctx) {
			super(ctx);
			args = new Shizuku.UserServiceArgs(new ComponentName(ctx, HomeAssistantDisplay.class))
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
			remote = IHomeAssistantDisplay.Stub.asInterface(binder);
			attachPending();
		}

		@Override
		public void onServiceDisconnected(ComponentName name) {
			remote = null;
			setMessage(R.string.desktop_failed);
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
			calls.execute(() -> {
				try {
					var surface = container.getSurface();
					if (surface == null || !surface.isValid()) return;
					int id = service.attach(surface, container.getWidth(), container.getHeight(), container.getDpi());
					Log.i("Fermata Desktop ", id, ": ", container.getWidth(), " x ", container.getHeight());
				} catch (RemoteException | RuntimeException ex) {
					main.post(() -> fail(ex));
				} finally {
					release(container);
				}
			});
		}

		private static void release(SurfaceContainer container) {
			if (container != null && container.getSurface() != null) container.getSurface().release();
		}

		@Override
		public void onClick(float x, float y) {
			anchorX = x;
			input(service -> service.tap(x, y));
		}

		@Override
		public void onScroll(float dx, float dy) {
			scrollX += dx;
			scrollY += dy;
			main.removeCallbacks(endScroll);
			main.postDelayed(endScroll, 120);
		}

		private interface Input {
			void send(IHomeAssistantDisplay service) throws RemoteException;
		}

		private void input(Input action) {
			var service = remote;
			if (closed || service == null) return;
			calls.execute(() -> {
				try {
					action.send(service);
				} catch (RemoteException | RuntimeException ex) {
					main.post(() -> fail(ex));
				}
			});
		}

		private void detach() {
			main.removeCallbacks(endScroll);
			scrollX = scrollY = 0;
			anchorX = -1;
			release(pending);
			pending = null;
			var service = remote;
			if (service != null) calls.execute(() -> {
				try {
					service.close();
				} catch (RemoteException ex) {
					Log.w(ex, "Desktop already disconnected");
				}
			});
		}

		@Override
		public void onSurfaceDestroyed(@NonNull SurfaceContainer container) {
			if (!closed) detach();
			release(container);
		}

		@Override
		public void onDestroy(@NonNull LifecycleOwner owner) {
			closed = true;
			Shizuku.removeBinderReceivedListener(onBinder);
			Shizuku.removeRequestPermissionResultListener(onPermission);
			getCarContext().getCarService(AppManager.class).setSurfaceCallback(null);
			detach();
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
			if (message != 0) return new MessageTemplate.Builder(getCarContext().getString(message))
					.setHeaderAction(Action.APP_ICON).build();
			var back = new Action.Builder().setIcon(new CarIcon.Builder(
					IconCompat.createWithResource(getCarContext(), R.drawable.back)).build())
					.setOnClickListener(() -> input(IHomeAssistantDisplay::back)).build();
			var apps = new Action.Builder().setIcon(new CarIcon.Builder(
					IconCompat.createWithResource(getCarContext(), R.drawable.home)).build())
					.setOnClickListener(() -> {
						anchorX = -1;
						input(IHomeAssistantDisplay::showLauncher);
					}).build();
			return new NavigationTemplate.Builder()
					.setActionStrip(new ActionStrip.Builder().addAction(back).addAction(apps).build())
					.setMapActionStrip(new ActionStrip.Builder().addAction(Action.PAN).build()).build();
		}
	}
}
