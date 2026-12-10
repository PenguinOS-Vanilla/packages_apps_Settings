/*
 * SPDX-FileCopyrightText: The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.penguin;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Outline;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.android.internal.logging.nano.MetricsProto;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settingslib.widget.LayoutPreference;

/** About Penguin OS: the release, the team, the design and the project links, in liquid glass. */
public class PenguinTeamFragment extends SettingsPreferenceFragment {

    private static final String KEY_PAGE = "penguin_team_page";
    private static final String GITHUB = "https://github.com/";
    private static final String WEBSITE = "https://penguinos.in";
    private static final String GITHUB_ORG = GITHUB + "Project-PenguinOS";
    private static final String DESIGNER_LOGIN = "myreze";

    private static final class Member {
        @IdRes final int tile;
        final String name;
        final String login;
        @DrawableRes final int avatar;

        Member(@IdRes int tile, String name, String login, @DrawableRes int avatar) {
            this.tile = tile;
            this.name = name;
            this.login = login;
            this.avatar = avatar;
        }
    }

    // Avatars are the members' GitHub profile pictures, bundled so the page works offline.
    private static final Member[] TEAM = {
        new Member(R.id.penguin_team_redducc, "Reducc", "redducc",
                R.drawable.penguin_team_redducc),
        new Member(R.id.penguin_team_saikiranworks, "Saikiran", "saikiranworks",
                R.drawable.penguin_team_saikiranworks),
        new Member(R.id.penguin_team_jendermine, "Jendermine", "jendermine",
                R.drawable.penguin_team_jendermine),
        new Member(R.id.penguin_team_venkat3620, "Venkat", "Venkat3620",
                R.drawable.penguin_team_venkat3620),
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
        LayoutPreference page = findPreference(KEY_PAGE);
        if (page == null) {
            return;
        }
        Context context = getPrefContext();

        String version = PenguinVersionPreferenceController.getVersion();
        if (TextUtils.isEmpty(version)) {
            version = getString(R.string.penguin_version_unknown);
        }
        ((TextView) page.findViewById(R.id.penguin_team_version))
                .setText(getString(R.string.penguin_team_release, version));
        ((TextView) page.findViewById(R.id.penguin_team_android)).setText(getString(
                R.string.penguin_team_android, Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY));
        glass(page.findViewById(R.id.penguin_team_release), 30, null);
        glass(page.findViewById(R.id.penguin_team_mark), 20, null);

        float tintAlpha = getResources().getFloat(R.dimen.penguin_team_tint_alpha);
        for (Member member : TEAM) {
            View tile = page.findViewById(member.tile);
            ImageView tint = tile.findViewById(R.id.penguin_tile_tint);
            tint.setImageResource(member.avatar);
            tint.setAlpha(tintAlpha);
            tint.setRenderEffect(frost(34));
            ((ImageView) tile.findViewById(R.id.penguin_tile_avatar))
                    .setImageResource(member.avatar);
            ((TextView) tile.findViewById(R.id.penguin_tile_name)).setText(member.name);
            ((TextView) tile.findViewById(R.id.penguin_tile_handle)).setText(member.login);
            tile.setContentDescription(getString(
                    R.string.penguin_team_profile_description, member.name, member.login));
            glass(tile, 30, tile.findViewById(R.id.penguin_tile_glass));
            tile.setOnClickListener(v -> open(GITHUB + member.login));
        }

        View art = page.findViewById(R.id.penguin_team_art);
        art.setClipToOutline(true);
        art.setOutlineProvider(new RoundOutline(30));
        View designer = page.findViewById(R.id.penguin_team_designer);
        designer.setBackgroundColor(context.getColor(R.color.penguin_glass_bar));
        glass(designer, 22, page.findViewById(R.id.penguin_team_designer_glass));
        designer.setContentDescription(getString(R.string.penguin_team_profile_description,
                getString(R.string.penguin_team_name_reze), DESIGNER_LOGIN));
        designer.setOnClickListener(v -> open(GITHUB + DESIGNER_LOGIN));
        frostBehind(art, designer, page.findViewById(R.id.penguin_team_designer_blur));
        roundThumb(page.findViewById(R.id.penguin_team_wall_phone));
        roundThumb(page.findViewById(R.id.penguin_team_wall_tablet));

        View links = page.findViewById(R.id.penguin_team_links);
        glass(links, 26, null);
        bindLink(page.findViewById(R.id.penguin_team_website), R.drawable.ic_penguin_logo,
                R.string.penguin_team_website_title, R.string.penguin_team_website_address,
                WEBSITE);
        bindLink(page.findViewById(R.id.penguin_team_github), R.drawable.ic_penguin_github,
                R.string.penguin_team_github_title, R.string.penguin_team_github_address,
                GITHUB_ORG);
    }

    private void bindLink(View row, @DrawableRes int icon, @StringRes int title,
            @StringRes int address, String url) {
        ((ImageView) row.findViewById(R.id.penguin_link_icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.penguin_link_title)).setText(title);
        ((TextView) row.findViewById(R.id.penguin_link_address)).setText(address);
        glass(row.findViewById(R.id.penguin_link_icon_frame), 23, null);
        row.setOnClickListener(v -> open(url));
    }

    /**
     * Glass behind a panel, or on {@code veil}: a layer between the panel's own tint and its
     * content, so the frost never washes out the text.
     */
    private void glass(View view, float radiusDp, @Nullable View veil) {
        PenguinGlassDrawable drawable =
                new PenguinGlassDrawable(getPrefContext(), radiusDp, veil != null);
        (veil != null ? veil : view).setBackground(drawable);
        view.setClipToOutline(true);
        view.setOutlineProvider(new RoundOutline(radiusDp));
    }

    /**
     * Blurs a copy of the art inside the designer bar, kept aligned with the art behind it so
     * the bar reads as frosted glass over the picture.
     */
    private static void frostBehind(View art, View bar, ImageView copy) {
        copy.setRenderEffect(frost(22));
        bar.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) copy.getLayoutParams();
            if (lp.width != art.getWidth() || lp.height != art.getHeight()) {
                lp.width = art.getWidth();
                lp.height = art.getHeight();
                copy.setLayoutParams(lp);
            }
            copy.setTranslationX(-bar.getLeft());
            copy.setTranslationY(-bar.getTop());
        });
    }

    private static RenderEffect frost(float radiusDp) {
        float radius = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, radiusDp,
                Resources.getSystem().getDisplayMetrics());
        ColorMatrix saturate = new ColorMatrix();
        saturate.setSaturation(1.6f);
        return RenderEffect.createChainEffect(
                RenderEffect.createColorFilterEffect(new ColorMatrixColorFilter(saturate)),
                RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP));
    }

    private static void roundThumb(View view) {
        view.setClipToOutline(true);
        view.setOutlineProvider(new RoundOutline(9));
    }

    private void open(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(getContext(), R.string.penguin_team_no_browser,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private static final class RoundOutline extends ViewOutlineProvider {
        private final float mRadiusDp;

        RoundOutline(float radiusDp) {
            mRadiusDp = radiusDp;
        }

        @Override
        public void getOutline(View view, Outline outline) {
            float density = view.getResources().getDisplayMetrics().density;
            outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), mRadiusDp * density);
        }
    }
}
