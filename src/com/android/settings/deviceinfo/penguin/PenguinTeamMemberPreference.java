/*
 * SPDX-FileCopyrightText: The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.penguin;

import android.content.Context;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.preference.Preference;
import androidx.preference.PreferenceViewHolder;

import com.android.settings.R;

/** A team member card: avatar, name, role and GitHub handle, shaped for its place in the list. */
public class PenguinTeamMemberPreference extends Preference {

    @DrawableRes
    private final int mAvatar;
    private final String mLogin;
    private final boolean mFirst;
    private final boolean mLast;

    public PenguinTeamMemberPreference(Context context, @DrawableRes int avatar, String login,
            boolean first, boolean last) {
        super(context);
        mAvatar = avatar;
        mLogin = login;
        mFirst = first;
        mLast = last;
        setLayoutResource(R.layout.penguin_team_member);
    }

    @Override
    public void onBindViewHolder(PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        ((ImageView) holder.findViewById(R.id.penguin_team_avatar)).setImageResource(mAvatar);
        ((TextView) holder.findViewById(R.id.penguin_team_handle))
                .setText(getContext().getString(R.string.penguin_team_github_handle, mLogin));

        int background;
        if (mFirst && mLast) {
            background = R.drawable.pengu_cw_sub_sin_rpl;
        } else if (mFirst) {
            background = R.drawable.pengu_cw_top_rpl;
        } else if (mLast) {
            background = R.drawable.pengu_cw_bot_rpl;
        } else {
            background = R.drawable.pengu_cw_mid_rpl;
        }
        holder.itemView.setBackgroundResource(background);

        // Cards in a group sit 1dp apart; the last one leaves the usual gap below the group.
        if (holder.itemView.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams lp =
                    (ViewGroup.MarginLayoutParams) holder.itemView.getLayoutParams();
            float density = getContext().getResources().getDisplayMetrics().density;
            lp.bottomMargin = Math.round((mLast ? 16 : 1) * density);
            holder.itemView.setLayoutParams(lp);
        }
    }
}
