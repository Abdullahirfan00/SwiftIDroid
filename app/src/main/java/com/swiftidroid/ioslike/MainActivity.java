package com.swiftidroid.ioslike;

import android.Manifest;
import android.app.AlertDialog;
import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.ContentProviderOperation;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Camera;
import android.database.Cursor;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.content.res.Configuration;
import android.telephony.SmsManager;
import android.provider.CalendarContract;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.DateFormat;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int PICK_PHOTO = 10;
    private static final int PICK_AUDIO = 11;
    private static final int PERMISSION_CONTACTS = 20;
    private static final int PERMISSION_CALENDAR = 21;
    private static final int PERMISSION_CAMERA = 22;
    private static final int PERMISSION_STORAGE = 23;
    private static final int PERMISSION_SMS = 24;
    private static final int PERMISSION_CONTACT_WRITE = 25;
    private static final int PERMISSION_CALL = 26;
    private static final int PERMISSION_CALENDAR_CREATE = 27;
    private static final int PERMISSION_NOTIFICATIONS = 28;
    private FrameLayout root;
    private LinearLayout page;
    private boolean dark;
    private int selectedApp = -1;
    private int ink, surface, card, muted, accent;
    private WebView browser;
    private Camera camera;
    private SurfaceView cameraSurface;
    private ImageView cameraShot;
    private android.media.MediaPlayer player;
    private boolean playerPrepared;
    private int cameraJpegRotation;
    private CountDownTimer timer;
    private TextView timerLabel;
    private String pendingRecipient;
    private String pendingMessage;
    private String pendingContactName;
    private String pendingContactPhone;
    private String pendingEventTitle;
    private String pendingPhone;
    private long pendingEventStart;
    private int pendingAlarmHour;
    private int pendingAlarmMinute;
    private Object backInvokedCallback;
    private String calcDisplay = "0";
    private double calcValue;
    private String calcOperator = "";
    private boolean calcFresh = true;

    private static final String[] APP_NAMES = {
            "Safari", "Photos", "Camera", "Phone", "Contacts", "Messages",
            "Settings", "Music", "Calendar", "Clock", "Calculator"
    };
    private static final String[] APP_ICONS = {
            "🧭", "🌄", "📷", "☎️", "👤", "💬", "⚙️", "♫", "🗓️", "⏱️", "＋"
    };
    private static final String[] APP_DESCRIPTIONS = {
            "Browse the web", "Your photo library", "Capture a moment", "Call someone",
            "People you know", "Send a text message", "Personalize Swift iDroid",
            "Listen to audio", "Plan your day", "Alarms and timers", "Quick calculations"
    };
    private static final int[] APP_COLORS = {
            0xff4b8ef7, 0xffd85c91, 0xff4c4d54, 0xff36bd70, 0xff5e9cf5,
            0xff32c976, 0xff8993a2, 0xfffa4a58, 0xfff5f5f7, 0xfffa9d35, 0xff272a32
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        dark = getPreferences(MODE_PRIVATE).getBoolean("dark", false);
        updatePalette();
        setContentView(R.layout.activity_main);
        root = findViewById(R.id.app_root);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int left, top, right, bottom;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(
                        android.view.WindowInsets.Type.statusBars()
                                | android.view.WindowInsets.Type.navigationBars()
                                | android.view.WindowInsets.Type.displayCutout());
                left = bars.left;
                top = bars.top;
                right = bars.right;
                bottom = bars.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
            }
            view.setPadding(left, top, right, bottom);
            return insets;
        });
        registerBackInvokedCallback();
        showHome();
    }

    @Override
    public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        updatePalette();
        if (selectedApp < 0) showHome();
        else openApp(selectedApp);
    }

    private void updatePalette() {
        surface = dark ? 0xff101116 : 0xfff2f3f8;
        card = dark ? 0xff202127 : Color.WHITE;
        ink = dark ? 0xfff5f6fa : 0xff171923;
        muted = dark ? 0xffa4a8b2 : 0xff777b87;
        accent = 0xff3978f6;
        if (root != null) root.setBackgroundColor(surface);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            android.view.WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                int lightBars = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(dark ? 0 : lightBars, lightBars);
            }
            if (android.os.Build.VERSION.SDK_INT < 35) {
                getWindow().setStatusBarColor(surface);
                getWindow().setNavigationBarColor(surface);
            }
        } else {
            getWindow().setStatusBarColor(surface);
            getWindow().setNavigationBarColor(surface);
            getWindow().getDecorView().setSystemUiVisibility(dark ? 0
                    : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
    }

    private void registerBackInvokedCallback() {
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            android.window.OnBackInvokedCallback callback = this::handleBack;
            backInvokedCallback = callback;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback);
        }
    }

    private void unregisterBackInvokedCallback() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && backInvokedCallback != null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(
                    (android.window.OnBackInvokedCallback) backInvokedCallback);
            backInvokedCallback = null;
        }
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h));
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private TextView label(String value, int size, boolean bold) {
        return text(value, size, ink, bold);
    }

    private TextView muted(String value, int size) {
        return text(value, size, muted, false);
    }

    private LinearLayout cardView() {
        LinearLayout v = column();
        v.setPadding(dp(16), dp(14), dp(16), dp(14));
        v.setBackground(round(card, 18));
        return v;
    }

    private android.graphics.drawable.GradientDrawable round(int color, int radius) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private Button button(String title, Runnable action) {
        Button b = new Button(this);
        b.setText(title);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTextColor(Color.WHITE);
        b.setBackground(round(accent, 14));
        b.setPadding(dp(14), 0, dp(14), 0);
        b.setOnClickListener(v -> action.run());
        return b;
    }

    private EditText input(String hint) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setTextSize(16);
        e.setTextColor(ink);
        e.setHintTextColor(muted);
        e.setHint(hint);
        e.setPadding(dp(14), 0, dp(14), 0);
        e.setBackground(round(dark ? 0xff30323a : 0xfff0f1f5, 14));
        return e;
    }

    private void beginPage(String title, boolean showBack) {
        releaseCamera();
        cameraSurface = null;
        cameraShot = null;
        if (browser != null && !title.equals("Safari")) {
            browser.stopLoading();
            browser.destroy();
            browser = null;
        }
        page = column();
        page.setBackgroundColor(surface);
        LinearLayout bar = row();
        bar.setPadding(dp(16), dp(8), dp(18), dp(8));
        if (showBack) {
            TextView back = text("‹", 34, accent, false);
            back.setGravity(Gravity.CENTER);
            bar.addView(back, lp(42, 48));
            back.setOnClickListener(v -> showHome());
        }
        TextView heading = label(title, 24, true);
        bar.addView(heading, new LinearLayout.LayoutParams(0, dp(48), 1));
        page.addView(bar);
        root.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(16), dp(4), dp(16), dp(24));
        int contentWidth = getResources().getConfiguration().screenWidthDp >= 720 ? dp(680) : -1;
        FrameLayout.LayoutParams pageParams = new FrameLayout.LayoutParams(
                contentWidth, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        scroll.addView(page, pageParams);
        scroll.setAlpha(0f);
        scroll.setTranslationY(dp(8));
        root.addView(scroll);
        scroll.animate().alpha(1f).translationY(0f).setDuration(220).start();
    }

    private void gap(LinearLayout target, int height) {
        target.addView(new View(this), lp(1, height));
    }

    private void showHome() {
        selectedApp = -1;
        beginPage("Swift iDroid", false);
        page.setPadding(dp(18), dp(6), dp(18), dp(20));
        TextView subtitle = muted("Your everyday tools, all in one place", 14);
        page.addView(subtitle);
        gap(page, 18);

        LinearLayout hero = column();
        hero.setPadding(dp(20), dp(20), dp(20), dp(20));
        android.graphics.drawable.GradientDrawable gradient = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xff6ba5ff, 0xff8874f8, 0xffc477e9});
        gradient.setCornerRadius(dp(24));
        hero.setBackground(gradient);
        hero.addView(text(DateFormat.getDateInstance(DateFormat.FULL).format(Calendar.getInstance().getTime())
                .toUpperCase(Locale.getDefault()), 12, 0xffeef3ff, true));
        gap(hero, 5);
        hero.addView(text("Good morning", 28, Color.WHITE, true));
        hero.addView(text("Your day, at a glance.", 15, 0xfff3efff, false));
        page.addView(hero, lp(-1, 142));
        gap(page, 20);
        page.addView(label("Explore", 21, true));
        gap(page, 10);
        addAppSection("Connect", new int[]{3, 4, 5});
        gap(page, 10);
        addAppSection("Discover & create", new int[]{0, 1, 2, 7});
        gap(page, 10);
        addAppSection("Plan & personalize", new int[]{8, 9, 10, 6});
        gap(page, 14);
        LinearLayout note = cardView();
        note.addView(label("Made for Android", 16, true));
        gap(note, 4);
        note.addView(muted("Every tool opens inside Swift iDroid. This original Android app is inspired by clean, friendly mobile design.", 13));
        page.addView(note, lp(-1, -2));
    }

    private void addAppSection(String title, int[] appIndices) {
        LinearLayout section = cardView();
        section.addView(label(title, 14, true));
        gap(section, 6);
        for (int i = 0; i < appIndices.length; i++) {
            int index = appIndices[i];
            LinearLayout item = row();
            item.setPadding(0, dp(7), 0, dp(7));
            TextView icon = text(APP_ICONS[index], 21, Color.WHITE, true);
            icon.setGravity(Gravity.CENTER);
            icon.setBackground(round(APP_COLORS[index], 14));
            item.addView(icon, lp(46, 46));
            LinearLayout copy = column();
            copy.setPadding(dp(12), 0, 0, 0);
            copy.addView(label(APP_NAMES[index], 15, true));
            copy.addView(muted(APP_DESCRIPTIONS[index], 12));
            item.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
            item.addView(text("›", 24, muted, false));
            item.setOnClickListener(v -> openApp(index));
            section.addView(item, lp(-1, -2));
            if (i < appIndices.length - 1) {
                View divider = new View(this);
                divider.setBackgroundColor(dark ? 0xff34363e : 0xffe6e7ec);
                LinearLayout.LayoutParams dividerParams = lp(-1, 1);
                dividerParams.setMargins(dp(58), 0, 0, 0);
                section.addView(divider, dividerParams);
            }
        }
        page.addView(section, lp(-1, -2));
    }

    private void openApp(int index) {
        selectedApp = index;
        switch (APP_NAMES[index]) {
            case "Safari": showBrowser(); break;
            case "Photos": showPhotos(); break;
            case "Camera": showCamera(); break;
            case "Phone": showPhone(); break;
            case "Contacts": showContacts(); break;
            case "Messages": showMessages(); break;
            case "Settings": showSettings(); break;
            case "Music": showMusic(); break;
            case "Calendar": showCalendar(); break;
            case "Clock": showClock(); break;
            case "Calculator": showCalculator(); break;
        }
    }

    private void showBrowser() {
        if (browser != null) {
            browser.stopLoading();
            browser.destroy();
            browser = null;
        }
        beginPage("Safari", true);
        LinearLayout addressRow = row();
        EditText address = input("Search or enter a website");
        address.setText("https://www.google.com");
        addressRow.addView(address, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button go = button("Go", () -> loadUrl(address));
        addressRow.addView(go, lp(70, 48));
        page.addView(addressRow);
        gap(page, 10);
        LinearLayout navigation = row();
        navigation.setGravity(Gravity.CENTER);
        addBrowserControl(navigation, "‹", () -> { if (browser != null && browser.canGoBack()) browser.goBack(); });
        addBrowserControl(navigation, "›", () -> { if (browser != null && browser.canGoForward()) browser.goForward(); });
        addBrowserControl(navigation, "↻", () -> { if (browser != null) browser.reload(); });
        page.addView(navigation, lp(-1, 44));
        gap(page, 8);
        try {
            browser = new WebView(this);
            browser.getSettings().setJavaScriptEnabled(true);
            browser.getSettings().setDomStorageEnabled(true);
            browser.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView view, String url) {
                    address.setText(url);
                }
            });
            browser.setWebChromeClient(new WebChromeClient());
            browser.loadUrl("https://www.google.com");
            page.addView(browser, lp(-1, 520));
        } catch (RuntimeException e) {
            browser = null;
            LinearLayout unavailable = cardView();
            unavailable.addView(label("Browser unavailable", 18, true));
            gap(unavailable, 6);
            unavailable.addView(muted("WebView could not start on this device. Update Android System WebView, clear its app cache, or try again.", 14));
            page.addView(unavailable, lp(-1, -2));
        }
        address.setOnEditorActionListener((v, actionId, event) -> { loadUrl(address); return true; });
    }

    private void addBrowserControl(LinearLayout controls, String icon, Runnable action) {
        Button control = button(icon, action);
        control.setTextSize(20);
        control.setTextColor(ink);
        control.setBackground(round(card, 13));
        LinearLayout.LayoutParams params = lp(62, 40);
        params.setMargins(dp(5), 0, dp(5), 0);
        controls.addView(control, params);
    }

    private void loadUrl(EditText address) {
        if (browser == null) {
            Toast.makeText(this, "Browser is unavailable on this device.", Toast.LENGTH_LONG).show();
            return;
        }
        String value = address.getText().toString().trim();
        if (value.isEmpty()) return;
        if (!value.contains("://")) {
            value = value.contains(" ") ? "https://www.google.com/search?q=" + Uri.encode(value) : "https://" + value;
        }
        address.setText(value);
        browser.loadUrl(value);
    }

    private void showPhotos() {
        beginPage("Photos", true);
        page.addView(label("Your memories", 20, true));
        gap(page, 8);
        page.addView(muted("Choose an image from your device to view it here.", 14));
        gap(page, 18);
        Button pick = button("Choose a photo", () -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            try {
                startActivityForResult(Intent.createChooser(intent, "Choose a photo"), PICK_PHOTO);
            } catch (android.content.ActivityNotFoundException e) {
                Toast.makeText(this, "No image picker is available on this device.", Toast.LENGTH_LONG).show();
            }
        });
        page.addView(pick, lp(-1, 52));
        gap(page, 16);
        ImageView image = new ImageView(this);
        image.setTag("photo_preview");
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setBackground(round(card, 20));
        page.addView(image, lp(-1, 360));
    }

    private void showCamera() {
        beginPage("Camera", true);
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            LinearLayout unavailable = cardView();
            unavailable.addView(label("Camera unavailable", 18, true));
            gap(unavailable, 6);
            unavailable.addView(muted("This device does not report a built-in or connected camera.", 14));
            page.addView(unavailable, lp(-1, -2));
            return;
        }
        page.addView(label("Capture a moment", 20, true));
        gap(page, 6);
        page.addView(muted("Take a photo with your device camera.", 14));
        gap(page, 16);
        cameraSurface = new SurfaceView(this);
        cameraSurface.setBackground(round(0xff171923, 20));
        SurfaceHolder holder = cameraSurface.getHolder();
        holder.addCallback(new SurfaceHolder.Callback() {
            @Override public void surfaceCreated(SurfaceHolder surfaceHolder) { startCamera(surfaceHolder); }
            @Override public void surfaceChanged(SurfaceHolder surfaceHolder, int format, int width, int height) {
                if (camera != null) {
                    try {
                        camera.setPreviewDisplay(surfaceHolder);
                        camera.startPreview();
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Unable to start camera preview.", Toast.LENGTH_LONG).show();
                    }
                }
            }
            @Override public void surfaceDestroyed(SurfaceHolder surfaceHolder) { releaseCamera(); }
        });
        page.addView(cameraSurface, lp(-1, 350));
        gap(page, 12);
        Button capture = button("Take photo", () -> {
            if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.CAMERA}, PERMISSION_CAMERA);
            } else if (android.os.Build.VERSION.SDK_INT <= 28
                    && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, PERMISSION_STORAGE);
            } else if (camera == null && cameraSurface != null) {
                startCamera(cameraSurface.getHolder());
            } else capturePhoto();
        });
        page.addView(capture, lp(-1, 54));
        gap(page, 18);
        cameraShot = new ImageView(this);
        cameraShot.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cameraShot.setBackground(round(card, 20));
        page.addView(cameraShot, lp(-1, 250));
    }

    private void startCamera(SurfaceHolder holder) {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return;
        if (camera != null) return;
        try {
            camera = Camera.open();
            int rotation;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.view.Display display = getDisplay();
                rotation = display == null ? android.view.Surface.ROTATION_0 : display.getRotation();
            } else {
                rotation = getWindowManager().getDefaultDisplay().getRotation();
            }
            int degrees = rotation == android.view.Surface.ROTATION_90 ? 90
                    : rotation == android.view.Surface.ROTATION_180 ? 180
                    : rotation == android.view.Surface.ROTATION_270 ? 270 : 0;
            Camera.CameraInfo info = new Camera.CameraInfo();
            Camera.getCameraInfo(0, info);
            int orientation = info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT
                    ? (360 - (info.orientation + degrees) % 360) % 360
                    : (info.orientation - degrees + 360) % 360;
            cameraJpegRotation = orientation;
            camera.setDisplayOrientation(orientation);
            camera.setPreviewDisplay(holder);
            camera.startPreview();
        } catch (Exception e) {
            releaseCamera();
            Toast.makeText(this, "Unable to access the device camera.", Toast.LENGTH_LONG).show();
        }
    }

    private void releaseCamera() {
        if (camera != null) {
            try {
                camera.release();
            } catch (RuntimeException ignored) {
                // The camera may already have been released by the system.
            } finally {
                camera = null;
            }
        }
    }

    private void capturePhoto() {
        if (camera == null) {
            Toast.makeText(this, "Camera is not ready yet.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Camera.Parameters parameters = camera.getParameters();
            parameters.setRotation(cameraJpegRotation);
            camera.setParameters(parameters);
            camera.takePicture(null, null, (bytes, activeCamera) -> {
                saveCapturedPhoto(bytes);
                if (cameraShot != null) cameraShot.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
                activeCamera.startPreview();
            });
        } catch (RuntimeException e) {
            Toast.makeText(this, "Unable to capture a photo.", Toast.LENGTH_LONG).show();
        }
    }

    private void saveCapturedPhoto(byte[] bytes) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, "SwiftIDroid-" + System.currentTimeMillis() + ".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Swift iDroid");
        }
        Uri destination;
        try {
            destination = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        } catch (RuntimeException e) {
            Toast.makeText(this, "Photo could not be saved.", Toast.LENGTH_LONG).show();
            return;
        }
        if (destination == null) {
            Toast.makeText(this, "Photo could not be saved.", Toast.LENGTH_LONG).show();
            return;
        }
        try (OutputStream output = getContentResolver().openOutputStream(destination)) {
            if (output == null) throw new java.io.IOException("No output stream");
            output.write(bytes);
            Toast.makeText(this, "Photo saved to Photos.", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            getContentResolver().delete(destination, null, null);
            Toast.makeText(this, "Photo could not be saved.", Toast.LENGTH_LONG).show();
        }
    }

    private void showPhone() {
        beginPage("Phone", true);
        EditText number = input("Enter a phone number");
        number.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        number.setTextSize(24);
        number.setGravity(Gravity.CENTER);
        page.addView(number, lp(-1, 62));
        gap(page, 16);
        String[][] keys = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"*", "0", "#"}};
        for (String[] line : keys) {
            LinearLayout row = row();
            row.setGravity(Gravity.CENTER);
            for (String key : line) {
                Button b = button(key, () -> number.append(key));
                b.setTextColor(ink);
                b.setBackground(round(card, 34));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(62), 1);
                p.setMargins(dp(8), dp(5), dp(8), dp(5));
                row.addView(b, p);
            }
            page.addView(row, lp(-1, -2));
        }
        gap(page, 10);
        page.addView(button("Call", () -> {
            String n = number.getText().toString().trim();
            if (n.isEmpty()) { Toast.makeText(this, "Enter a number first.", Toast.LENGTH_SHORT).show(); return; }
            placeCall(n);
        }), lp(-1, 52));
        gap(page, 8);
        page.addView(button("Delete last digit", () -> {
            int len = number.length();
            if (len > 0) number.getText().delete(len - 1, len);
        }), lp(-1, 48));
    }

    private void placeCall(String number) {
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            pendingPhone = number;
            requestPermissions(new String[]{Manifest.permission.CALL_PHONE}, PERMISSION_CALL);
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_CALL, Uri.fromParts("tel", number, null)));
        } catch (SecurityException | android.content.ActivityNotFoundException e) {
            Toast.makeText(this, "Calling is unavailable on this device.", Toast.LENGTH_LONG).show();
        }
    }

    private void showContacts() {
        beginPage("Contacts", true);
        page.addView(label("People", 20, true));
        gap(page, 8);
        page.addView(button("Add a contact", this::showAddContact), lp(-1, 50));
        gap(page, 8);
        page.addView(button("Show saved contacts", this::loadContacts), lp(-1, 50));
        gap(page, 12);
        LinearLayout list = column();
        list.setTag("contacts_list");
        page.addView(list, lp(-1, -2));
    }

    private void showAddContact() {
        LinearLayout form = column();
        form.setPadding(dp(20), dp(12), dp(20), 0);
        EditText name = input("Full name");
        EditText phone = input("Phone number");
        phone.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        form.addView(name, lp(-1, 50));
        gap(form, 10);
        form.addView(phone, lp(-1, 50));
        new AlertDialog.Builder(this)
                .setTitle("New contact")
                .setView(form)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    pendingContactName = name.getText().toString().trim();
                    pendingContactPhone = phone.getText().toString().trim();
                    if (pendingContactName.isEmpty()) {
                        Toast.makeText(this, "Enter a contact name.", Toast.LENGTH_SHORT).show();
                    } else if (pendingContactPhone.isEmpty()) {
                        Toast.makeText(this, "Enter a phone number.", Toast.LENGTH_SHORT).show();
                    } else if (checkSelfPermission(Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{Manifest.permission.WRITE_CONTACTS}, PERMISSION_CONTACT_WRITE);
                    } else saveContact();
                }).show();
    }

    private void saveContact() {
        ArrayList<ContentProviderOperation> operations = new ArrayList<>();
        operations.add(ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build());
        operations.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, pendingContactName)
                .build());
        if (pendingContactPhone != null && !pendingContactPhone.isEmpty()) {
            operations.add(ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                    .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                    .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, pendingContactPhone)
                    .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                    .build());
        }
        try {
            getContentResolver().applyBatch(ContactsContract.AUTHORITY, operations);
            Toast.makeText(this, "Contact saved.", Toast.LENGTH_SHORT).show();
            if (checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) loadContacts();
        } catch (Exception e) {
            Toast.makeText(this, "Unable to save this contact.", Toast.LENGTH_LONG).show();
        }
    }

    private void loadContacts() {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, PERMISSION_CONTACTS);
            return;
        }
        LinearLayout list = page.findViewWithTag("contacts_list");
        if (list == null) return;
        list.removeAllViews();
        try (Cursor c = getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE NOCASE")) {
            if (c != null && c.moveToFirst()) {
                do {
                    String name = c.getString(0);
                    String phone = c.getString(1);
                    LinearLayout item = row();
                    item.setPadding(dp(4), dp(10), dp(4), dp(10));
                    TextView icon = text("👤", 18, Color.WHITE, true);
                    icon.setGravity(Gravity.CENTER);
                    icon.setBackground(round(0xff5e9cf5, 24));
                    item.addView(icon, lp(42, 42));
                    LinearLayout details = column();
                    details.setPadding(dp(12), 0, 0, 0);
                    details.addView(label(name == null ? "Unnamed contact" : name, 15, true));
                    details.addView(muted(phone == null ? "" : phone, 13));
                    item.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
                    item.addView(text("›", 24, muted, false));
                    item.setOnClickListener(v -> new AlertDialog.Builder(this)
                            .setTitle(name == null ? "Contact" : name)
                            .setItems(new String[]{"Call", "Send a message"}, (dialog, action) -> {
                                if (phone == null || phone.trim().isEmpty()) {
                                    Toast.makeText(this, "This contact has no phone number.", Toast.LENGTH_SHORT).show();
                                } else if (action == 0) placeCall(phone);
                                else {
                                    showMessages();
                                    EditText to = page.findViewWithTag("message_recipient");
                                    if (to != null) to.setText(phone);
                                }
                            }).show());
                    list.addView(item);
                    View divider = new View(this);
                    divider.setBackgroundColor(dark ? 0xff34363e : 0xffe6e7ec);
                    LinearLayout.LayoutParams dividerParams = lp(-1, 1);
                    dividerParams.setMargins(dp(54), 0, 0, 0);
                    list.addView(divider, dividerParams);
                } while (c.moveToNext());
            } else list.addView(muted("No contacts with phone numbers found.", 14));
        } catch (SecurityException e) {
            Toast.makeText(this, "Contacts permission is required to show saved contacts.", Toast.LENGTH_LONG).show();
        }
    }

    private void showMessages() {
        beginPage("Messages", true);
        page.addView(label("Messages", 20, true));
        gap(page, 10);
        EditText recipient = input("Phone number");
        recipient.setTag("message_recipient");
        recipient.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        page.addView(recipient, lp(-1, 50));
        gap(page, 10);
        EditText body = input("Your message");
        body.setTag("message_body");
        body.setSingleLine(false);
        body.setGravity(Gravity.TOP | Gravity.START);
        page.addView(body, lp(-1, 130));
        gap(page, 12);
        page.addView(button("Send message", () ->
                sendMessage(recipient.getText().toString().trim(), body.getText().toString().trim())), lp(-1, 52));
        gap(page, 12);
        TextView sent = muted("Messages you send will appear here.", 14);
        sent.setTag("message_history");
        page.addView(sent, lp(-1, -2));
    }

    private void sendMessage(String recipient, String message) {
        if (recipient.isEmpty() || message.isEmpty()) {
            Toast.makeText(this, "Enter a phone number and message.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            pendingRecipient = recipient;
            pendingMessage = message;
            requestPermissions(new String[]{Manifest.permission.SEND_SMS}, PERMISSION_SMS);
            return;
        }
        try {
            SmsManager sms = getSystemService(SmsManager.class);
            if (sms == null) {
                Toast.makeText(this, "SMS is unavailable on this device.", Toast.LENGTH_LONG).show();
                return;
            }
            ArrayList<String> parts = sms.divideMessage(message);
            if (parts.size() > 1) sms.sendMultipartTextMessage(recipient, null, parts, null, null);
            else sms.sendTextMessage(recipient, null, message, null, null);
            TextView history = page.findViewWithTag("message_history");
            if (history != null) {
                history.setText("To " + recipient + "\n\n" + message + "\n\nSent to your mobile network.");
                history.setTextColor(ink);
            }
            Toast.makeText(this, "Message sent to mobile network.", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Unable to send this SMS. Check your SIM and message settings.", Toast.LENGTH_LONG).show();
        }
    }

    private void clearAppCache() {
        try {
            if (browser != null) browser.clearCache(true);
            android.webkit.CookieManager cookieManager = android.webkit.CookieManager.getInstance();
            if (cookieManager != null) cookieManager.removeAllCookies(null);
            deleteContents(getCacheDir());
            deleteContents(getCodeCacheDir());
            Toast.makeText(this, "App cache cleared.", Toast.LENGTH_LONG).show();
        } catch (RuntimeException e) {
            Toast.makeText(this, "The cache could not be cleared. Use Android app settings.", Toast.LENGTH_LONG).show();
        }
    }

    private void deleteContents(java.io.File directory) {
        if (directory == null || !directory.isDirectory()) return;
        java.io.File[] files = directory.listFiles();
        if (files == null) return;
        for (java.io.File file : files) {
            if (file.isDirectory()) deleteContents(file);
            file.delete();
        }
    }

    private void showSettings() {
        beginPage("Settings", true);
        page.addView(label("Appearance", 20, true));
        gap(page, 10);
        LinearLayout themeRow = cardView();
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        themeRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView desc = label("Dark appearance", 16, true);
        themeRow.addView(desc, new LinearLayout.LayoutParams(0, dp(52), 1));
        android.widget.Switch toggle = new android.widget.Switch(this);
        toggle.setChecked(dark);
        themeRow.addView(toggle);
        toggle.setOnCheckedChangeListener((button, checked) -> {
            dark = checked;
            getPreferences(MODE_PRIVATE).edit().putBoolean("dark", dark).apply();
            updatePalette();
            showSettings();
        });
        page.addView(themeRow, lp(-1, 76));
        gap(page, 22);
        page.addView(label("App storage", 20, true));
        gap(page, 8);
        LinearLayout cacheRow = cardView();
        cacheRow.addView(muted("Clear temporary app and WebView cache if Swift iDroid is not responding.", 14));
        gap(cacheRow, 10);
        cacheRow.addView(button("Clear cache", this::clearAppCache), lp(-1, 52));
        page.addView(cacheRow, lp(-1, -2));
        gap(page, 20);
        page.addView(label("About", 20, true));
        gap(page, 10);
        LinearLayout about = cardView();
        about.addView(label("Swift iDroid iOS", 17, true));
        gap(about, 5);
        about.addView(muted("An original Android app with an iOS-inspired visual style. It does not run or emulate Apple's software.", 14));
        page.addView(about, lp(-1, -2));
        gap(page, 20);
        page.addView(label("Privacy", 20, true));
        gap(page, 8);
        LinearLayout privacy = cardView();
        privacy.addView(muted("Device features request access only when you use them. Calls, messages, contacts, calendar events, photos, and audio remain under Android's controls.", 14));
        page.addView(privacy, lp(-1, -2));
    }

    private void showMusic() {
        beginPage("Music", true);
        page.addView(label("Your library", 20, true));
        gap(page, 8);
        page.addView(muted("Pick an audio file stored on your device.", 14));
        gap(page, 16);
        Button choose = button("Choose audio", () -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.setType("audio/*");
            pick.addCategory(Intent.CATEGORY_OPENABLE);
            try {
                startActivityForResult(pick, PICK_AUDIO);
            } catch (android.content.ActivityNotFoundException e) {
                Toast.makeText(this, "No file picker is available on this device.", Toast.LENGTH_LONG).show();
            }
        });
        page.addView(choose, lp(-1, 52));
        gap(page, 18);
        TextView status = label("Nothing playing", 18, true);
        status.setTag("music_status");
        status.setGravity(Gravity.CENTER);
        page.addView(status, lp(-1, 120));
        Button play = button("Play / Pause", () -> {
            if (player == null) {
                Toast.makeText(this, "Choose a song first.", Toast.LENGTH_SHORT).show();
            } else if (!playerPrepared) {
                Toast.makeText(this, "Audio is still loading.", Toast.LENGTH_SHORT).show();
            } else if (player.isPlaying()) {
                player.pause();
                playButtonText("Resume");
            } else {
                player.start();
                playButtonText("Pause");
            }
        });
        play.setTag("music_play");
        page.addView(play, lp(-1, 52));
        gap(page, 8);
        page.addView(button("Stop", () -> {
            if (player != null) {
                try {
                    if (playerPrepared) player.stop();
                } catch (RuntimeException ignored) {
                    // The player may have become invalid while an audio file was loading.
                } finally {
                    player.release();
                    player = null;
                    playerPrepared = false;
                }
            }
            TextView t = page.findViewWithTag("music_status");
            if (t != null) t.setText("Playback stopped");
            playButtonText("Play / Pause");
        }), lp(-1, 48));
    }

    private void playButtonText(String value) {
        if (page == null) return;
        Button button = page.findViewWithTag("music_play");
        if (button != null) button.setText(value);
    }

    private void startAudio(Uri uri) {
        try {
            if (player != null) { player.release(); player = null; }
            playerPrepared = false;
            player = new android.media.MediaPlayer();
            player.setDataSource(this, uri);
            player.setOnPreparedListener(mp -> {
                playerPrepared = true;
                mp.start();
                TextView status = page == null ? null : page.findViewWithTag("music_status");
                if (status != null) status.setText("Now playing");
                playButtonText("Pause");
            });
            player.setOnErrorListener((mp, what, extra) -> {
                playerPrepared = false;
                Toast.makeText(this, "This audio file could not be played.", Toast.LENGTH_LONG).show();
                return true;
            });
            player.prepareAsync();
        } catch (Exception e) {
            playerPrepared = false;
            Toast.makeText(this, "Unable to open this audio file.", Toast.LENGTH_LONG).show();
        }
    }

    private void showCalendar() {
        beginPage("Calendar", true);
        page.addView(label("Your schedule", 20, true));
        gap(page, 8);
        page.addView(button("Create an event", this::createEvent), lp(-1, 52));
        gap(page, 8);
        page.addView(button("Show upcoming events", this::loadEvents), lp(-1, 52));
        gap(page, 12);
        LinearLayout events = column();
        events.setTag("events_list");
        page.addView(events, lp(-1, -2));
    }

    private void createEvent() {
        EditText title = input("Event title");
        new AlertDialog.Builder(this)
                .setTitle("New event")
                .setView(title)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Choose date", (dialog, which) -> {
                    pendingEventTitle = title.getText().toString().trim();
                    if (pendingEventTitle.isEmpty()) {
                        Toast.makeText(this, "Enter an event title.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Calendar now = Calendar.getInstance();
                    DatePickerDialog datePicker = new DatePickerDialog(this, (view, year, month, day) -> {
                        Calendar selected = Calendar.getInstance();
                        selected.set(year, month, day);
                        int hour = (now.get(Calendar.HOUR_OF_DAY) + 1) % 24;
                        if (now.get(Calendar.HOUR_OF_DAY) == 23
                                && year == now.get(Calendar.YEAR)
                                && month == now.get(Calendar.MONTH)
                                && day == now.get(Calendar.DAY_OF_MONTH)) {
                            selected.add(Calendar.DAY_OF_YEAR, 1);
                        }
                        new TimePickerDialog(this, (timeView, selectedHour, minute) -> {
                            selected.set(Calendar.HOUR_OF_DAY, selectedHour);
                            selected.set(Calendar.MINUTE, minute);
                            selected.set(Calendar.SECOND, 0);
                            selected.set(Calendar.MILLISECOND, 0);
                            pendingEventStart = selected.getTimeInMillis();
                            if (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED
                                    || checkSelfPermission(Manifest.permission.WRITE_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
                                requestPermissions(new String[]{Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR},
                                        PERMISSION_CALENDAR_CREATE);
                            } else saveEvent();
                        }, hour, now.get(Calendar.MINUTE), false).show();
                    }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH));
                    datePicker.show();
                }).show();
    }

    private void saveEvent() {
        long calendarId = -1;
        try (Cursor calendars = getContentResolver().query(CalendarContract.Calendars.CONTENT_URI,
                new String[]{CalendarContract.Calendars._ID},
                CalendarContract.Calendars.VISIBLE + "=1", null, CalendarContract.Calendars._ID + " ASC")) {
            if (calendars != null && calendars.moveToFirst()) calendarId = calendars.getLong(0);
        } catch (SecurityException e) {
            Toast.makeText(this, "Calendar access is required to save events.", Toast.LENGTH_LONG).show();
            return;
        }
        if (calendarId < 0) {
            Toast.makeText(this, "No writable calendar is available on this device.", Toast.LENGTH_LONG).show();
            return;
        }
        ContentValues values = new ContentValues();
        values.put(CalendarContract.Events.CALENDAR_ID, calendarId);
        values.put(CalendarContract.Events.TITLE, pendingEventTitle);
        values.put(CalendarContract.Events.DTSTART, pendingEventStart);
        values.put(CalendarContract.Events.DTEND, pendingEventStart + 60 * 60 * 1000L);
        values.put(CalendarContract.Events.EVENT_TIMEZONE, java.util.TimeZone.getDefault().getID());
        try {
            Uri event = getContentResolver().insert(CalendarContract.Events.CONTENT_URI, values);
            if (event == null) throw new IllegalStateException("Calendar provider did not create an event");
            Toast.makeText(this, "Event added to your calendar.", Toast.LENGTH_SHORT).show();
            if (page.findViewWithTag("events_list") != null) loadEvents();
        } catch (Exception e) {
            Toast.makeText(this, "Unable to save this calendar event.", Toast.LENGTH_LONG).show();
        }
    }

    private void loadEvents() {
        if (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, PERMISSION_CALENDAR);
            return;
        }
        LinearLayout list = page.findViewWithTag("events_list");
        if (list == null) return;
        list.removeAllViews();
        long now = System.currentTimeMillis();
        try (Cursor c = getContentResolver().query(CalendarContract.Events.CONTENT_URI,
                new String[]{CalendarContract.Events.TITLE, CalendarContract.Events.DTSTART},
                CalendarContract.Events.DTSTART + ">=?", new String[]{String.valueOf(now)},
                CalendarContract.Events.DTSTART + " ASC")) {
            if (c != null && c.moveToFirst()) {
                int count = 0;
                do {
                    String title = c.getString(0);
                    String date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                            .format(c.getLong(1));
                    LinearLayout item = cardView();
                    item.addView(label(title == null ? "Untitled event" : title, 16, true));
                    item.addView(muted(date, 13));
                    LinearLayout.LayoutParams p = lp(-1, -2);
                    p.setMargins(0, 0, 0, dp(8));
                    list.addView(item, p);
                    count++;
                } while (c.moveToNext() && count < 30);
            } else list.addView(muted("No upcoming events.", 14));
        } catch (SecurityException e) {
            Toast.makeText(this, "Calendar permission is required to show events.", Toast.LENGTH_LONG).show();
        }
    }

    private void showClock() {
        beginPage("Clock", true);
        TextView current = label(DateFormat.getTimeInstance(DateFormat.SHORT).format(Calendar.getInstance().getTime()), 40, true);
        current.setGravity(Gravity.CENTER);
        page.addView(current, lp(-1, 150));
        page.addView(muted(DateFormat.getDateInstance(DateFormat.FULL).format(Calendar.getInstance().getTime()), 14));
        gap(page, 24);
        page.addView(label("Timer", 20, true));
        gap(page, 8);
        EditText seconds = input("Duration in seconds");
        seconds.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        page.addView(seconds, lp(-1, 50));
        gap(page, 8);
        timerLabel = label("Ready", 18, true);
        timerLabel.setGravity(Gravity.CENTER);
        page.addView(timerLabel, lp(-1, 55));
        page.addView(button("Start timer", () -> {
            String value = seconds.getText().toString().trim();
            long duration;
            try {
                duration = Long.parseLong(value);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Enter a valid duration in seconds.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (duration <= 0 || duration > Long.MAX_VALUE / 1000) {
                Toast.makeText(this, "Enter a supported duration greater than zero.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (timer != null) timer.cancel();
            timer = new CountDownTimer(duration * 1000, 1000) {
                public void onTick(long left) {
                    if (timerLabel != null) timerLabel.setText(String.format(Locale.getDefault(), "%d:%02d", left / 60000, (left / 1000) % 60));
                }
                public void onFinish() {
                    if (timerLabel != null) timerLabel.setText("Time is up");
                    Toast.makeText(MainActivity.this, "Timer finished.", Toast.LENGTH_LONG).show();
                }
            }.start();
        }), lp(-1, 52));
        gap(page, 8);
        page.addView(button("Cancel timer", () -> {
            if (timer != null) {
                timer.cancel();
                timer = null;
            }
            if (timerLabel != null) timerLabel.setText("Timer cancelled");
        }), lp(-1, 48));
        gap(page, 8);
        page.addView(button("Set an alarm", () -> {
            Calendar now = Calendar.getInstance();
            new TimePickerDialog(this, (view, hour, minute) -> {
                pendingAlarmHour = hour;
                pendingAlarmMinute = minute;
                if (android.os.Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, PERMISSION_NOTIFICATIONS);
                } else scheduleAlarm();
            }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), false).show();
        }), lp(-1, 52));
    }

    private void scheduleAlarm() {
        Calendar alarmTime = Calendar.getInstance();
        alarmTime.set(Calendar.HOUR_OF_DAY, pendingAlarmHour);
        alarmTime.set(Calendar.MINUTE, pendingAlarmMinute);
        alarmTime.set(Calendar.SECOND, 0);
        alarmTime.set(Calendar.MILLISECOND, 0);
        if (alarmTime.getTimeInMillis() <= System.currentTimeMillis()) alarmTime.add(Calendar.DAY_OF_YEAR, 1);
        Intent receiver = new Intent(this, AlarmNotificationReceiver.class);
        PendingIntent alarmIntent = PendingIntent.getBroadcast(this, 1, receiver,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent openApp = new Intent(this, MainActivity.class);
        PendingIntent showIntent = PendingIntent.getActivity(this, 2, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager manager = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (manager == null) {
            Toast.makeText(this, "Alarms are unavailable on this device.", Toast.LENGTH_LONG).show();
            return;
        }
        if (android.os.Build.VERSION.SDK_INT >= 31
                && !manager.canScheduleExactAlarms()) {
            Intent settings = new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
            settings.setData(Uri.parse("package:" + getPackageName()));
            try {
                startActivity(settings);
                Toast.makeText(this, "Allow exact alarms in Android settings to schedule this alarm.",
                        Toast.LENGTH_LONG).show();
            } catch (android.content.ActivityNotFoundException e) {
                Toast.makeText(this, "This device cannot grant exact alarm access.",
                        Toast.LENGTH_LONG).show();
            }
            return;
        }
        try {
            manager.setAlarmClock(new AlarmManager.AlarmClockInfo(alarmTime.getTimeInMillis(), showIntent), alarmIntent);
            Toast.makeText(this, "Alarm set for " + DateFormat.getTimeInstance(DateFormat.SHORT)
                    .format(alarmTime.getTime()), Toast.LENGTH_LONG).show();
        } catch (SecurityException e) {
            Toast.makeText(this, "Exact alarm access was denied. Allow it in Android settings.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showCalculator() {
        beginPage("Calculator", true);
        TextView display = label(calcDisplay, 42, false);
        display.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        display.setPadding(dp(10), 0, dp(10), 0);
        page.addView(display, lp(-1, 118));
        String[][] keys = {{"AC", "±", "%", "÷"}, {"7", "8", "9", "×"},
                {"4", "5", "6", "−"}, {"1", "2", "3", "+"}, {"0", ".", "⌫", "="}};
        for (String[] line : keys) {
            LinearLayout row = row();
            row.setGravity(Gravity.CENTER);
            for (String key : line) {
                Button b = button(key, () -> calculatorKey(key, display));
                b.setTextSize(21);
                b.setTextColor("÷×−+=".contains(key) ? Color.WHITE : ink);
                b.setBackground(round("÷×−+=".contains(key) ? 0xffff9f32 : card, 34));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(61), 1);
                p.setMargins(dp(4), dp(4), dp(4), dp(4));
                row.addView(b, p);
            }
            page.addView(row, lp(-1, -2));
        }
    }

    private void calculatorKey(String key, TextView display) {
        if (key.equals("AC")) {
            calcDisplay = "0"; calcValue = 0; calcOperator = ""; calcFresh = true;
        } else if ("÷×−+".contains(key)) {
            calcValue = parseDisplay(); calcOperator = key; calcFresh = true;
        } else if (key.equals("=")) {
            double right = calcFresh ? 0.0 : parseDisplay();
            switch (calcOperator) {
                case "+": calcValue += right; break;
                case "−": calcValue -= right; break;
                case "×": calcValue *= right; break;
                case "÷":
                    if (right == 0) { calcDisplay = "Cannot divide by zero"; display.setText(calcDisplay); calcFresh = true; return; }
                    calcValue /= right; break;
            }
            calcDisplay = format(calcValue); calcFresh = true; calcOperator = "";
        } else if (key.equals("±")) {
            if (!calcDisplay.equals("0")) calcDisplay = calcDisplay.startsWith("-") ? calcDisplay.substring(1) : "-" + calcDisplay;
        } else if (key.equals("%")) {
            calcDisplay = format(parseDisplay() / 100.0);
        } else if (key.equals("⌫")) {
            calcDisplay = calcDisplay.length() <= 1 ? "0" : calcDisplay.substring(0, calcDisplay.length() - 1);
        } else {
            if (calcFresh) { calcDisplay = key.equals(".") ? "0." : key; calcFresh = false; }
            else if (key.equals(".") && calcDisplay.contains(".")) return;
            else calcDisplay = calcDisplay.equals("0") && !key.equals(".") ? key : calcDisplay + key;
        }
        display.setText(calcDisplay);
    }

    private double parseDisplay() {
        try { return Double.parseDouble(calcDisplay); }
        catch (NumberFormatException e) { return 0; }
    }

    private String format(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return "Error";
        if (value == Math.rint(value) && Math.abs(value) < 1e15) return String.format(Locale.US, "%.0f", value);
        return String.format(Locale.US, "%.8f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        if (requestCode == PICK_AUDIO && data.getData() != null) {
            startAudio(data.getData());
        } else if (requestCode == PICK_PHOTO && data.getData() != null) {
            showPhotos();
            ImageView image = page.findViewWithTag("photo_preview");
            if (image != null) image.setImageURI(data.getData());
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        boolean granted = results.length > 0;
        for (int result : results) granted &= result == PackageManager.PERMISSION_GRANTED;
        if (!granted) {
            Toast.makeText(this, "Permission was not granted.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (requestCode == PERMISSION_CONTACTS) loadContacts();
        else if (requestCode == PERMISSION_CALENDAR) loadEvents();
        else if (requestCode == PERMISSION_CAMERA && cameraSurface != null) startCamera(cameraSurface.getHolder());
        else if (requestCode == PERMISSION_STORAGE && cameraSurface != null) capturePhoto();
        else if (requestCode == PERMISSION_SMS) sendMessage(pendingRecipient, pendingMessage);
        else if (requestCode == PERMISSION_CONTACT_WRITE) saveContact();
        else if (requestCode == PERMISSION_CALL && pendingPhone != null) placeCall(pendingPhone);
        else if (requestCode == PERMISSION_CALENDAR_CREATE) saveEvent();
        else if (requestCode == PERMISSION_NOTIFICATIONS) scheduleAlarm();
    }

    @Override
    public void onBackPressed() {
        if (android.os.Build.VERSION.SDK_INT < 33) {
            handleBack();
        } else {
            super.onBackPressed();
        }
    }

    private void handleBack() {
        if (browser != null && browser.canGoBack()) {
            browser.goBack();
            return;
        }
        if (browser != null) {
            browser.stopLoading();
            browser.destroy();
            browser = null;
        }
        showHome();
    }

    @Override
    protected void onDestroy() {
        unregisterBackInvokedCallback();
        if (timer != null) timer.cancel();
        releaseCamera();
        if (player != null) {
            try {
                player.release();
            } catch (RuntimeException ignored) {
            } finally {
                player = null;
                playerPrepared = false;
            }
        }
        if (browser != null) {
            try {
                browser.stopLoading();
                browser.destroy();
            } catch (RuntimeException ignored) {
            } finally {
                browser = null;
            }
        }
        super.onDestroy();
    }
}
