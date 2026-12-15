/*
 * Copyright (C) 2024-2026 Lunaris AOSP
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.display;

import android.app.settings.SettingsEnums;
import android.os.Bundle;
import android.provider.Settings;

import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

public class DynamicIslandSettings extends SettingsPreferenceFragment {

    private static final String KEY_ENGINE = "status_bar_island_engine";
    private static final String KEY_PENGUIN_WIDTH = "status_bar_dynamic_island_penguin_width_scale";
    private static final String KEY_FLUID_MOTION = "status_bar_dynamic_island_fluid_motion";
    private static final String KEY_IOS_HEIGHT = "status_bar_dynamic_island_ios_height";
    private static final String KEY_ICONS_DOT = "status_bar_dynamic_island_covered_icons_dot";
    private static final int ENGINE_PENGUIN = 0;

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.dynamic_island_settings);

        // The width option only applies to the Penguin island; Lunaris Bar has its own.
        updatePenguinOptions(
                Settings.System.getInt(getContentResolver(), KEY_ENGINE, ENGINE_PENGUIN));
        Preference engine = findPreference(KEY_ENGINE);
        if (engine != null) {
            Preference.OnPreferenceChangeListener previous = engine.getOnPreferenceChangeListener();
            engine.setOnPreferenceChangeListener((preference, newValue) -> {
                if (previous != null && !previous.onPreferenceChange(preference, newValue)) {
                    return false;
                }
                try {
                    updatePenguinOptions(Integer.parseInt(String.valueOf(newValue)));
                } catch (NumberFormatException e) {
                    updatePenguinOptions(ENGINE_PENGUIN);
                }
                return true;
            });
        }
    }

    private void updatePenguinOptions(int engine) {
        for (String key : new String[] {
                KEY_PENGUIN_WIDTH, KEY_FLUID_MOTION, KEY_IOS_HEIGHT, KEY_ICONS_DOT}) {
            Preference preference = findPreference(key);
            if (preference != null) {
                preference.setVisible(engine == ENGINE_PENGUIN);
            }
        }
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.SETTINGS_SYSTEM_CATEGORY;
    }
}
