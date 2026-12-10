/*
 * SPDX-FileCopyrightText: The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.penguin;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settingslib.widget.LayoutPreference;

/** About Penguin OS team: who builds Penguin OS, each linked to their GitHub profile. */
public class PenguinTeamFragment extends SettingsPreferenceFragment {

    private static final String KEY_HEADER = "penguin_team_header";
    private static final String KEY_MEMBERS = "penguin_team_members";
    private static final String GITHUB = "https://github.com/";

    private static final class Member {
        final String name;
        @StringRes final int role;
        final String login;
        @DrawableRes final int avatar;

        Member(String name, @StringRes int role, String login, @DrawableRes int avatar) {
            this.name = name;
            this.role = role;
            this.login = login;
            this.avatar = avatar;
        }
    }

    // Avatars are the members' GitHub profile pictures, bundled so the page works offline.
    private static final Member[] TEAM = {
        new Member("Reducc", R.string.penguin_team_role_founder, "redducc",
                R.drawable.penguin_team_redducc),
        new Member("Saikiran", R.string.penguin_team_role_co_lead, "saikiranworks",
                R.drawable.penguin_team_saikiranworks),
        new Member("Jendermine", R.string.penguin_team_role_core, "jendermine",
                R.drawable.penguin_team_jendermine),
        new Member("Venkat", R.string.penguin_team_role_core, "Venkat3620",
                R.drawable.penguin_team_venkat3620),
        new Member("Reze", R.string.penguin_team_role_designer, "myreze",
                R.drawable.penguin_team_myreze),
    };

    @Override
    public int getMetricsCategory() {
        return MetricsProto.MetricsEvent.VIEW_UNKNOWN;
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.penguin_team;
    }

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        super.onCreatePreferences(savedInstanceState, rootKey);
        Context context = getPrefContext();

        LayoutPreference header = findPreference(KEY_HEADER);
        if (header != null) {
            String version = PenguinVersionPreferenceController.getVersion();
            if (TextUtils.isEmpty(version)) {
                version = getString(R.string.penguin_version_unknown);
            }
            ((TextView) header.findViewById(R.id.penguin_team_version)).setText(getString(
                    R.string.penguin_team_header_version, version,
                    Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY));
        }

        PreferenceCategory members = findPreference(KEY_MEMBERS);
        if (members == null) {
            return;
        }
        for (int i = 0; i < TEAM.length; i++) {
            Member member = TEAM[i];
            PenguinTeamMemberPreference preference = new PenguinTeamMemberPreference(context,
                    member.avatar, member.login, i == 0, i == TEAM.length - 1);
            preference.setKey("penguin_team_" + member.login);
            preference.setTitle(member.name);
            preference.setSummary(member.role);
            preference.setOrder(i);
            preference.setIntent(
                    new Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB + member.login)));
            members.addPreference(preference);
        }
    }

    @Override
    public boolean onPreferenceTreeClick(Preference preference) {
        Intent intent = preference.getIntent();
        if (intent != null && Intent.ACTION_VIEW.equals(intent.getAction())) {
            try {
                startActivity(intent);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(getContext(), R.string.penguin_team_no_browser,
                        Toast.LENGTH_SHORT).show();
            }
            return true;
        }
        return super.onPreferenceTreeClick(preference);
    }
}
