package com.elerivero.calculave;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.RelativeLayout;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.getcapacitor.BridgeActivity;
import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.appupdate.AppUpdateOptions;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.InstallStatus;
import com.google.android.play.core.install.model.UpdateAvailability;
import com.google.android.play.core.review.ReviewInfo;
import com.google.android.play.core.review.ReviewManager;
import com.google.android.play.core.review.ReviewManagerFactory;

public class MainActivity extends BridgeActivity {

    private static final int COLOR_LIGHT_BG = Color.parseColor("#F7F9FC");
    private static final int COLOR_DARK_BG = Color.parseColor("#060A14");
    private static final String WHATSAPP_PKG = "com.whatsapp";
    private static final String WHATSAPP_BUSINESS_PKG = "com.whatsapp.w4b";

    private ViewGroup rootContainer;
    private WebView appWebView;
    private View adBannerContainer;
    private AppUpdateManager appUpdateManager;
    private boolean updatePromptShownThisSession = false;

    private final ActivityResultLauncher<IntentSenderRequest> inAppUpdateLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartIntentSenderForResult(),
                    result -> {
                        // Si el usuario cancela, continuamos usando la app sin bucles molestos
                    }
            );

    private final View.OnLayoutChangeListener bannerLayoutChangeListener =
            (v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
                if ((bottom - top) != (oldBottom - oldTop) || top != oldTop) {
                    updateWebViewBottomMargin();
                }
            };

    private int lastAppliedBottomMargin = -1;
    private int currentBottomInsetPx = 0;
    private int currentBgColor = COLOR_DARK_BG;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window window = getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, false);

        // Verificar actualizaciones disponibles en Google Play Store (In-App Updates)
        appUpdateManager = AppUpdateManagerFactory.create(this);
        checkForPlayStoreUpdates();

        appWebView = getBridge() != null ? getBridge().getWebView() : null;
        if (appWebView == null) return;

        // Endurecimiento explícito del WebView (defensa en profundidad)
        hardenWebViewSettings(appWebView);

        // Puente nativo ligero para tema, modo Debug, WhatsApp directo y Play Review
        appWebView.addJavascriptInterface(new NativeUxBridge(), "CalculaVENative");

        View parent = (View) appWebView.getParent();
        if (parent instanceof ViewGroup container) {
            rootContainer = container;

            // Tema inicial inmediato según sistema (sin parpadeo)
            boolean systemIsDark = (getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            applySystemBarsTheme(!systemIsDark);

            // Manejo limpio de Edge-to-Edge: status bar arriba, nav bar + IME abajo
            ViewCompat.setOnApplyWindowInsetsListener(rootContainer, (v, insets) -> {
                Insets bars = insets.getInsets(
                        WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
                );
                Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());

                v.setPadding(bars.left, bars.top, bars.right, 0);
                currentBottomInsetPx = Math.max(bars.bottom, ime.bottom);
                updateWebViewBottomMargin();
                return insets;
            });
            ViewCompat.requestApplyInsets(rootContainer);

            // Escuchar únicamente inserción/eliminación del banner AdMob (0 recorridos en cada frame)
            attachExistingBannerIfPresent(rootContainer);
            rootContainer.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
                @Override
                public void onChildViewAdded(View parentView, View child) {
                    if (child != appWebView && isAdBannerWrapper(child)) {
                        trackAdBanner(child);
                    }
                }

                @Override
                public void onChildViewRemoved(View parentView, View child) {
                    if (child == adBannerContainer) {
                        untrackAdBanner();
                        updateWebViewBottomMargin();
                    }
                }
            });
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        resumePendingPlayStoreUpdate();
    }

    @Override
    public void onDestroy() {
        untrackAdBanner();
        if (rootContainer != null) {
            rootContainer.setOnHierarchyChangeListener(null);
        }
        super.onDestroy();
    }

    private void checkForPlayStoreUpdates() {
        if (appUpdateManager == null || updatePromptShownThisSession) return;
        appUpdateManager.getAppUpdateInfo()
                .addOnSuccessListener(info -> {
                    if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
                        if (info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                            startInAppUpdate(info, AppUpdateType.IMMEDIATE);
                        } else if (info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) {
                            startInAppUpdate(info, AppUpdateType.FLEXIBLE);
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    // Silencioso en builds locales/offline o dispositivos sin Play Store
                });
    }

    private void resumePendingPlayStoreUpdate() {
        if (appUpdateManager == null) return;
        appUpdateManager.getAppUpdateInfo()
                .addOnSuccessListener(info -> {
                    if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                        startInAppUpdate(info, AppUpdateType.IMMEDIATE);
                    } else if (info.installStatus() == InstallStatus.DOWNLOADED) {
                        appUpdateManager.completeUpdate();
                    }
                })
                .addOnFailureListener(e -> {
                    // Silencioso si no hay Play Store disponible
                });
    }

    private void startInAppUpdate(AppUpdateInfo info, int updateType) {
        if (appUpdateManager == null) return;
        try {
            updatePromptShownThisSession = true;
            appUpdateManager.startUpdateFlowForResult(
                    info,
                    inAppUpdateLauncher,
                    AppUpdateOptions.newBuilder(updateType).build()
            );
        } catch (Exception ignored) {
            // No interrumpir el arranque de la calculadora si falla el flujo de actualización
        }
    }

    private boolean isPackageInstalled(String packageName) {
        try {
            getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private String resolveInstalledWhatsAppPackage() {
        if (isPackageInstalled(WHATSAPP_PKG)) return WHATSAPP_PKG;
        if (isPackageInstalled(WHATSAPP_BUSINESS_PKG)) return WHATSAPP_BUSINESS_PKG;
        return null;
    }

    private void copyToNativeClipboard(String text) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null && text != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("CalculaVE", text));
        }
    }

    private void launchDirectWhatsAppShare(String text) {
        if (text == null || text.trim().isEmpty()) return;
        copyToNativeClipboard(text);

        String waPkg = resolveInstalledWhatsAppPackage();
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_TEXT, text);

        if (waPkg != null) {
            sendIntent.setPackage(waPkg);
            try {
                startActivity(sendIntent);
                return;
            } catch (Exception ignored) {
                sendIntent.setPackage(null);
            }
        }

        try {
            startActivity(Intent.createChooser(sendIntent, "Compartir con..."));
        } catch (Exception ignored) {
            // El texto ya quedó copiado en el portapapeles
        }
    }

    private void launchWhatsAppDirectChat(String phoneDigits, String text) {
        if (text != null && !text.trim().isEmpty()) {
            copyToNativeClipboard(text);
        }
        String cleanPhone = phoneDigits != null ? phoneDigits.replaceAll("[^0-9]", "") : "";
        String url = "https://wa.me/" + cleanPhone + "?text=" + Uri.encode(text != null ? text : "");
        Intent viewIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));

        String waPkg = resolveInstalledWhatsAppPackage();
        if (waPkg != null) {
            viewIntent.setPackage(waPkg);
            try {
                startActivity(viewIntent);
                return;
            } catch (Exception ignored) {
                viewIntent.setPackage(null);
            }
        }

        try {
            startActivity(viewIntent);
        } catch (Exception ignored) {
            // Fallback seguro si no hay navegador o WhatsApp
        }
    }

    private void launchPlayStoreReview() {
        try {
            ReviewManager manager = ReviewManagerFactory.create(this);
            manager.requestReviewFlow().addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    ReviewInfo reviewInfo = task.getResult();
                    manager.launchReviewFlow(this, reviewInfo);
                } else {
                    openPlayStoreListing();
                }
            });
        } catch (Exception e) {
            openPlayStoreListing();
        }
    }

    private void openPlayStoreListing() {
        String pkg = getPackageName();
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + pkg)));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=" + pkg)));
            } catch (Exception ignored) {
                // Sin navegador disponible
            }
        }
    }

    private void hardenWebViewSettings(WebView webView) {
        WebSettings settings = webView.getSettings();
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setGeolocationEnabled(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            settings.setSafeBrowsingEnabled(true);
        }
    }

    private void attachExistingBannerIfPresent(ViewGroup container) {
        int count = container.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = container.getChildAt(i);
            if (child != appWebView && isAdBannerWrapper(child)) {
                trackAdBanner(child);
                break;
            }
        }
    }

    private void trackAdBanner(View banner) {
        if (adBannerContainer == banner) return;
        untrackAdBanner();
        adBannerContainer = banner;
        adBannerContainer.setBackgroundColor(currentBgColor);
        adBannerContainer.addOnLayoutChangeListener(bannerLayoutChangeListener);
        updateWebViewBottomMargin();
    }

    private void untrackAdBanner() {
        if (adBannerContainer != null) {
            adBannerContainer.removeOnLayoutChangeListener(bannerLayoutChangeListener);
            adBannerContainer = null;
        }
    }

    private void updateWebViewBottomMargin() {
        if (rootContainer == null || appWebView == null) return;

        int bannerReservedPx = measureTrackedBannerHeight();
        int targetMargin = Math.max(currentBottomInsetPx, bannerReservedPx);

        if (targetMargin != lastAppliedBottomMargin) {
            lastAppliedBottomMargin = targetMargin;
            appWebView.post(() -> {
                if (appWebView == null || rootContainer == null) return;
                ViewGroup.LayoutParams wlp = appWebView.getLayoutParams();
                if (wlp instanceof ViewGroup.MarginLayoutParams marginLp) {
                    if (marginLp.bottomMargin != targetMargin) {
                        marginLp.bottomMargin = targetMargin;
                        appWebView.setLayoutParams(marginLp);
                        rootContainer.requestLayout();
                        rootContainer.invalidate();
                    }
                }
            });
        }
    }

    private int measureTrackedBannerHeight() {
        if (adBannerContainer == null || adBannerContainer.getVisibility() != View.VISIBLE) {
            return 0;
        }
        int h = adBannerContainer.getHeight();
        if (h <= 0) return 0;

        int bottomMargin = 0;
        ViewGroup.LayoutParams lp = adBannerContainer.getLayoutParams();
        if (lp instanceof ViewGroup.MarginLayoutParams marginLp) {
            bottomMargin = marginLp.bottomMargin;
        }
        return h + bottomMargin;
    }

    private boolean isAdBannerWrapper(View view) {
        return view instanceof RelativeLayout && containsAdView((ViewGroup) view);
    }

    private boolean containsAdView(ViewGroup group) {
        int count = group.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = group.getChildAt(i);
            String cls = child.getClass().getName();
            if (cls.contains("AdView") || cls.contains("gms.ads")) {
                return true;
            }
            if (child instanceof ViewGroup nested && containsAdView(nested)) {
                return true;
            }
        }
        return false;
    }

    private void applySystemBarsTheme(boolean isLight) {
        currentBgColor = isLight ? COLOR_LIGHT_BG : COLOR_DARK_BG;
        Window window = getWindow();
        window.getDecorView().setBackgroundColor(currentBgColor);

        if (rootContainer != null) {
            rootContainer.setBackgroundColor(currentBgColor);
        }
        if (adBannerContainer != null) {
            adBannerContainer.setBackgroundColor(currentBgColor);
        }
        if (appWebView != null) {
            appWebView.setBackgroundColor(currentBgColor);
        }

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        controller.setAppearanceLightStatusBars(isLight);
        controller.setAppearanceLightNavigationBars(isLight);
    }

    private final class NativeUxBridge {
        @SuppressWarnings("unused")
        @JavascriptInterface
        public boolean isDebugBuild() {
            return (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        }

        @SuppressWarnings("unused")
        @JavascriptInterface
        public void setSystemBarsTheme(boolean isLight) {
            runOnUiThread(() -> applySystemBarsTheme(isLight));
        }

        @SuppressWarnings("unused")
        @JavascriptInterface
        public void shareToWhatsApp(String text) {
            runOnUiThread(() -> launchDirectWhatsAppShare(text));
        }

        @SuppressWarnings("unused")
        @JavascriptInterface
        public void openWhatsAppChat(String phoneDigits, String text) {
            runOnUiThread(() -> launchWhatsAppDirectChat(phoneDigits, text));
        }

        @SuppressWarnings("unused")
        @JavascriptInterface
        public void requestInAppReview() {
            runOnUiThread(() -> launchPlayStoreReview());
        }
    }
}
