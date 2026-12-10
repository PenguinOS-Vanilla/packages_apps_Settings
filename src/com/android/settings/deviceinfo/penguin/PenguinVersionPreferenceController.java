/*
 * SPDX-FileCopyrightText: The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.penguin;

import android.content.Context;
import android.os.SystemProperties;
import android.text.TextUtils;

import com.android.settings.R;
import com.android.settings.core.BasePreferenceController;

/** Shows the PenguinOS release, such as 17.1, in About phone. */
public class PenguinVersionPreferenceController extends BasePreferenceController {

    static final String PROP_VERSION = "ro.aospa.version";

    public PenguinVersionPreferenceController(Context context, String key) {
        super(context, key);
    }

    @Override
    public int getAvailabilityStatus() {
        return AVAILABLE;
    }

    @Override
    public CharSequence getSummary() {
        String version = getVersion();
        return TextUtils.isEmpty(version)
                ? mContext.getString(R.string.penguin_version_unknown) : version;
    }

    static String getVersion() {
        return SystemProperties.get(PROP_VERSION, "").trim();
    }
}
