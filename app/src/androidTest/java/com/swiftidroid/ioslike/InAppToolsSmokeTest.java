package com.swiftidroid.ioslike;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.test.InstrumentationTestCase;
import android.view.View;
import android.view.ViewParent;
import android.widget.TextView;

public class InAppToolsSmokeTest extends InstrumentationTestCase {
    private static final String[] APP_NAMES = {
            "Safari", "Photos", "Camera", "Phone", "Contacts", "Messages",
            "Settings", "Music", "Calendar", "Clock", "Calculator"
    };

    public void testAllInAppToolsOpenAndReturnHome() throws Exception {
        Instrumentation instrumentation = getInstrumentation();
        Intent launch = new Intent(instrumentation.getTargetContext(), MainActivity.class);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Activity activity = instrumentation.startActivitySync(launch);

        try {
            for (String appName : APP_NAMES) {
                final boolean[] opened = {false};
                instrumentation.runOnMainSync(() -> {
                    TextView appLabel = findText(activity.getWindow().getDecorView(), appName);
                    if (appLabel == null) return;
                    View clickTarget = appLabel;
                    while (clickTarget != null && !clickTarget.isClickable()) {
                        ViewParent parent = clickTarget.getParent();
                        clickTarget = parent instanceof View ? (View) parent : null;
                    }
                    opened[0] = clickTarget != null && clickTarget.performClick();
                });
                assertTrue("Could not open " + appName + " from the in-app menu", opened[0]);
                instrumentation.waitForIdleSync();

                final boolean[] screenShown = {false};
                instrumentation.runOnMainSync(() -> {
                    screenShown[0] = findText(activity.getWindow().getDecorView(), appName) != null;
                });
                assertTrue(appName + " screen did not appear", screenShown[0]);

                final boolean[] returnedHome = {false};
                instrumentation.runOnMainSync(() -> {
                    TextView back = findText(activity.getWindow().getDecorView(), "‹");
                    returnedHome[0] = back != null && back.performClick();
                });
                assertTrue("Could not return from " + appName, returnedHome[0]);
                instrumentation.waitForIdleSync();

                final boolean[] homeShown = {false};
                instrumentation.runOnMainSync(() -> {
                    homeShown[0] = findText(activity.getWindow().getDecorView(), "Explore") != null;
                });
                assertTrue("Home screen did not reappear after " + appName, homeShown[0]);
            }
        } finally {
            instrumentation.runOnMainSync(activity::finish);
        }
    }

    private TextView findText(View view, String text) {
        if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) {
            return (TextView) view;
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView match = findText(group.getChildAt(i), text);
                if (match != null) return match;
            }
        }
        return null;
    }
}
