/*
 * SPDX-FileCopyrightText: 2026 The LineageOS Project
 * SPDX-FileCopyrightText: 2026 kenway214
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.custom.networktraffic;

import android.app.settings.SettingsEnums;
import android.content.ContentResolver;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;

import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settings.widget.SeekBarPreference;

/** The status bar network speed icon: on or off, refresh rate, auto hide and layout. */
public class NetworkTrafficSettings extends SettingsPreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final int DEFAULT_REFRESH_SECONDS = 4;

    private SwitchPreferenceCompat mEnabled;
    private SeekBarPreference mRefresh;
    private SwitchPreferenceCompat mAutoHide;
    private ListPreference mLayout;
    private SeekBarPreference mTextSize;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        addPreferencesFromResource(R.xml.network_traffic_settings);
        getActivity().setTitle(R.string.network_traffic_settings_title);

        mEnabled = findPreference(Settings.System.NETWORK_SPEED_ENABLED);
        mEnabled.setChecked(get(Settings.System.NETWORK_SPEED_ENABLED, 0) != 0);
        mEnabled.setOnPreferenceChangeListener(this);

        mRefresh = findPreference(Settings.System.NETWORK_SPEED_REFRESH_INTERVAL);
        mRefresh.setProgress(Math.max(1, Math.min(6,
                get(Settings.System.NETWORK_SPEED_REFRESH_INTERVAL, DEFAULT_REFRESH_SECONDS))));
        mRefresh.setOnPreferenceChangeListener(this);
        updateRefreshSummary(mRefresh.getProgress());

        mAutoHide = findPreference(Settings.System.NETWORK_SPEED_AUTO_HIDE);
        mAutoHide.setChecked(get(Settings.System.NETWORK_SPEED_AUTO_HIDE, 0) != 0);
        mAutoHide.setOnPreferenceChangeListener(this);

        mLayout = findPreference(Settings.System.NETWORK_SPEED_LAYOUT);
        mLayout.setValue(String.valueOf(get(Settings.System.NETWORK_SPEED_LAYOUT, 1)));
        mLayout.setOnPreferenceChangeListener(this);

        mTextSize = findPreference(Settings.System.NETWORK_SPEED_TEXT_SIZE);
        mTextSize.setProgress(Math.max(80, Math.min(120,
                get(Settings.System.NETWORK_SPEED_TEXT_SIZE, 100))));
        mTextSize.setOnPreferenceChangeListener(this);
        updateTextSizeSummary(mTextSize.getProgress());

        updateEnabledStates(mEnabled.isChecked());
    }

    private int get(String key, int def) {
        return Settings.System.getIntForUser(getContentResolver(), key, def,
                UserHandle.USER_CURRENT);
    }

    private void put(String key, int value) {
        Settings.System.putIntForUser(getContentResolver(), key, value, UserHandle.USER_CURRENT);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (preference == mEnabled) {
            boolean on = (Boolean) newValue;
            put(Settings.System.NETWORK_SPEED_ENABLED, on ? 1 : 0);
            updateEnabledStates(on);
        } else if (preference == mRefresh) {
            int seconds = (Integer) newValue;
            put(Settings.System.NETWORK_SPEED_REFRESH_INTERVAL, seconds);
            updateRefreshSummary(seconds);
        } else if (preference == mAutoHide) {
            put(Settings.System.NETWORK_SPEED_AUTO_HIDE, (Boolean) newValue ? 1 : 0);
        } else if (preference == mLayout) {
            put(Settings.System.NETWORK_SPEED_LAYOUT, Integer.parseInt((String) newValue));
        } else if (preference == mTextSize) {
            int percent = (Integer) newValue;
            put(Settings.System.NETWORK_SPEED_TEXT_SIZE, percent);
            updateTextSizeSummary(percent);
        }
        return true;
    }

    private void updateRefreshSummary(int seconds) {
        mRefresh.setSummary(getResources().getQuantityString(
                R.plurals.network_speed_refresh_interval_summary, seconds, seconds));
    }

    private void updateTextSizeSummary(int percent) {
        mTextSize.setSummary(getString(R.string.network_speed_text_size_summary, percent));
    }

    private void updateEnabledStates(boolean enabled) {
        mRefresh.setEnabled(enabled);
        mAutoHide.setEnabled(enabled);
        mLayout.setEnabled(enabled);
        mTextSize.setEnabled(enabled);
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.SETTINGS_SYSTEM_CATEGORY;
    }
}
