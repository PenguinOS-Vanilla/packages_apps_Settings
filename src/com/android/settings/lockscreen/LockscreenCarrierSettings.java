/*
 * SPDX-FileCopyrightText: 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.lockscreen;

import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.EditTextPreference;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settingslib.search.SearchIndexable;

/** Shows, hides or renames the carrier name on the lock screen. */
@SearchIndexable
public class LockscreenCarrierSettings extends SettingsPreferenceFragment {

    private static final String KEY_CUSTOM_TEXT = "lockscreen_show_custom_carrier_text";

    private EditTextPreference mCustomText;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.lockscreen_carrier_settings);

        mCustomText = findPreference(KEY_CUSTOM_TEXT);
        if (mCustomText != null) {
            mCustomText.setText(readCustomText());
            updateCustomTextSummary(readCustomText());
            mCustomText.setOnPreferenceChangeListener((preference, newValue) -> {
                final String text = newValue == null ? "" : newValue.toString().trim();
                Settings.System.putStringForUser(getContentResolver(),
                        Settings.System.LOCKSCREEN_SHOW_CUSTOM_CARRIER_TEXT, text,
                        UserHandle.USER_CURRENT);
                updateCustomTextSummary(text);
                return true;
            });
        }
    }

    private String readCustomText() {
        final String text = Settings.System.getStringForUser(getContentResolver(),
                Settings.System.LOCKSCREEN_SHOW_CUSTOM_CARRIER_TEXT, UserHandle.USER_CURRENT);
        return text == null ? "" : text;
    }

    private void updateCustomTextSummary(String text) {
        mCustomText.setSummary(TextUtils.isEmpty(text)
                ? getString(R.string.lockscreen_custom_carrier_text_summary)
                : text);
    }

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.CUSTOM;
    }

    public static final BaseSearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider(R.xml.lockscreen_carrier_settings);
}
