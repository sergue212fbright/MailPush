package app.mailpush.companion;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared support page. Neither entry point supplies account data or log files. */
public final class SupportActivity extends Activity {
    private static final Uri ISSUE_FORM = Uri.parse(
            "https://github.com/sergue212fbright/MailPush/issues/new?template=bug_report.yml");

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        SettingsUi ui = new SettingsUi(this);
        LinearLayout root = ui.column();
        ui.showPage(root, R.string.mailpush_support_title);
        LinearLayout card = ui.card(root);
        ui.text(card, getString(R.string.mailpush_support_scope), 16, ui.textColor());
        ui.text(card, getString(R.string.mailpush_support_public), 14, ui.mutedColor());

        long build = installedBuild();
        int api = Build.VERSION.SDK_INT;
        CheckBox versions = new CheckBox(this);
        if (build >= 0) {
            ui.divider(card);
            versions.setText(R.string.mailpush_support_versions);
            versions.setMinHeight(ui.dp(48));
            versions.setTag("mailpush.support_versions");
            card.addView(versions);
            ui.text(card, versionSummary(build, api), 14, ui.mutedColor());
        }

        // Create the external intent only on a tap. The page and its settings are local.
        TextView fallback = new TextView(this);
        ui.button(root, getString(R.string.mailpush_support_open), "mailpush.support_open", true, v -> {
            Intent intent = issueIntent(versions.isChecked(), build, api);
            try {
                startActivity(intent);
            } catch (ActivityNotFoundException | SecurityException unavailable) {
                fallback.setVisibility(View.VISIBLE);
            }
        });
        fallback.setText(getString(R.string.mailpush_support_no_browser, ISSUE_FORM));
        fallback.setTextColor(ui.textColor());
        fallback.setTextIsSelectable(true);
        fallback.setVisibility(View.GONE);
        root.addView(fallback);
    }

    private long installedBuild() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).getLongVersionCode();
        } catch (PackageManager.NameNotFoundException unavailable) {
            return -1;
        }
    }

    private static String versionSummary(long build, int api) {
        return "MailPush build " + build + ", Android API " + api;
    }

    private static Intent issueIntent(boolean includeVersions, long build, int api) {
        // The only optional form field is derived from two numbers. Never forward a caller's intent.
        Uri uri = includeVersions && build >= 0
                ? ISSUE_FORM.buildUpon().appendQueryParameter("versions", versionSummary(build, api)).build()
                : ISSUE_FORM;
        return new Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE);
    }
}
