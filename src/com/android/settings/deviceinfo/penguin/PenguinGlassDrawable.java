/*
 * SPDX-FileCopyrightText: The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.penguin;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.settings.R;

/**
 * A liquid glass panel: a fill, a light rim that is brightest at the top-left corner and fades
 * along the sides, and a soft highlight across the top edge. Used as a background over the page
 * colour, or as a foreground over a tinted backdrop when {@code veil} is set.
 */
public class PenguinGlassDrawable extends Drawable {

    private final float mRadius;
    private final float mRimWidth;
    private final float mDensity;
    private final int mRimStrong;
    private final int mRimFaint;
    private final int mRimEnd;
    private final int mHighlight;
    private final Paint mFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF mRect = new RectF();

    public PenguinGlassDrawable(Context context, float radiusDp, boolean veil) {
        mDensity = context.getResources().getDisplayMetrics().density;
        mRadius = radiusDp * mDensity;
        mRimWidth = 1.2f * mDensity;
        mRimStrong = context.getColor(R.color.penguin_glass_rim_strong);
        mRimFaint = context.getColor(R.color.penguin_glass_rim_faint);
        mRimEnd = context.getColor(R.color.penguin_glass_rim_end);
        mHighlight = context.getColor(R.color.penguin_glass_highlight);
        mFill.setColor(context.getColor(
                veil ? R.color.penguin_glass_veil : R.color.penguin_glass_fill));
        mEdge.setStyle(Paint.Style.STROKE);
        mEdge.setStrokeWidth(mDensity);
        mEdge.setColor(context.getColor(R.color.penguin_glass_edge));
        mRim.setStyle(Paint.Style.STROKE);
        mRim.setStrokeWidth(mRimWidth);
    }

    @Override
    protected void onBoundsChange(@NonNull Rect bounds) {
        super.onBoundsChange(bounds);
        float w = bounds.width();
        float h = bounds.height();
        // 140deg in CSS terms: from the top-left corner towards the bottom-right one.
        mRim.setShader(new LinearGradient(bounds.left, bounds.top, bounds.left + w * 0.8f,
                bounds.top + h, new int[] {mRimStrong, mRimFaint, mRimFaint, mRimEnd},
                new float[] {0f, 0.32f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        float glow = Math.min(h, 28 * mDensity);
        mGlow.setShader(new LinearGradient(0, bounds.top, 0, bounds.top + glow,
                mHighlight, mHighlight & 0x00FFFFFF, Shader.TileMode.CLAMP));
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        mRect.set(getBounds());
        canvas.drawRoundRect(mRect, mRadius, mRadius, mFill);
        canvas.drawRoundRect(mRect, mRadius, mRadius, mGlow);
        float half = mDensity / 2f;
        mRect.inset(half, half);
        canvas.drawRoundRect(mRect, mRadius - half, mRadius - half, mEdge);
        float inset = mRimWidth / 2f;
        mRect.set(getBounds());
        mRect.inset(inset, inset);
        canvas.drawRoundRect(mRect, mRadius - inset, mRadius - inset, mRim);
    }

    @Override
    public void getOutline(@NonNull Outline outline) {
        outline.setRoundRect(getBounds(), mRadius);
    }

    @Override
    public void setAlpha(int alpha) {
        mFill.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        mFill.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
