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
    private static final String KEY_CARD_STYLE = "status_bar_dynamic_island_card_style";
    private static final String KEY_POPUP_COLOR = "status_bar_dynamic_island_popup_color_mode";
    private static final String KEY_COS_GLASS = "status_bar_dynamic_island_cos_glass";
    private static final String KEY_CARD_TOP = "status_bar_dynamic_island_card_top_offset";
    private static final String KEY_CARD_SIDE = "status_bar_dynamic_island_card_side_margin";
    private static final String KEY_CARD_PADDING = "status_bar_dynamic_island_card_padding";
    private static final String KEY_LOOK = "status_bar_dynamic_island_style";
    private static final String KEY_LENS_ALERT = "status_bar_dynamic_island_lens_alert";
    private static final String KEY_LENS_AOD = "status_bar_dynamic_island_lens_aod";
    private static final int ENGINE_PENGUIN = 0;
    private static final int LOOK_LENS = 1;
    private static final int CARD_STYLE_IOS = 1;

    private int mEngine = ENGINE_PENGUIN;
    private int mCardStyle;
    private int mLook;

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

        mLook = Settings.System.getInt(getContentResolver(), KEY_LOOK, 0);
        Preference look = findPreference(KEY_LOOK);
        if (look != null) {
            Preference.OnPreferenceChangeListener previous = look.getOnPreferenceChangeListener();
            look.setOnPreferenceChangeListener((preference, newValue) -> {
                if (previous != null && !previous.onPreferenceChange(preference, newValue)) {
                    return false;
                }
                mLook = "1".equals(String.valueOf(newValue)) ? LOOK_LENS : 0;
                updateVisibility();
                return true;
            });
        }

        // The iOS card style draws every card pitch black: no background colour, no glass.
        updateCardStyleOptions(
                Settings.System.getInt(getContentResolver(), KEY_CARD_STYLE, 0));
        Preference cardStyle = findPreference(KEY_CARD_STYLE);
        if (cardStyle != null) {
            Preference.OnPreferenceChangeListener previous =
                    cardStyle.getOnPreferenceChangeListener();
            cardStyle.setOnPreferenceChangeListener((preference, newValue) -> {
                if (previous != null && !previous.onPreferenceChange(preference, newValue)) {
                    return false;
                }
                try {
                    updateCardStyleOptions(Integer.parseInt(String.valueOf(newValue)));
                } catch (NumberFormatException e) {
                    updateCardStyleOptions(0);
                }
                return true;
            });
        }
    }

    private void updateCardStyleOptions(int style) {
        mCardStyle = style;
        updateVisibility();
    }

    private void updatePenguinOptions(int engine) {
        mEngine = engine;
        updateVisibility();
    }

    // Card style, glass and card placement only exist in the Penguin island; Lunaris Bar
    // still reads the popup colour.
    private void updateVisibility() {
        final boolean penguin = mEngine == ENGINE_PENGUIN;
        final boolean ios = penguin && mCardStyle == CARD_STYLE_IOS;
        for (String key : new String[] {
                KEY_LOOK, KEY_FLUID_MOTION, KEY_ICONS_DOT,
                KEY_CARD_STYLE, KEY_CARD_TOP, KEY_CARD_SIDE, KEY_CARD_PADDING}) {
            setVisible(key, penguin);
        }
        final boolean lens = penguin && mLook == LOOK_LENS;
        setVisible(KEY_PENGUIN_WIDTH, penguin && !lens);
        setVisible(KEY_IOS_HEIGHT, penguin && !lens);
        setVisible(KEY_LENS_ALERT, lens);
        setVisible(KEY_LENS_AOD, lens);
        setVisible(KEY_COS_GLASS, penguin && !ios);
        setVisible(KEY_POPUP_COLOR, !ios);
    }

    private void setVisible(String key, boolean visible) {
        Preference preference = findPreference(key);
        if (preference != null) {
            preference.setVisible(visible);
        }
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.SETTINGS_SYSTEM_CATEGORY;
    }
}
