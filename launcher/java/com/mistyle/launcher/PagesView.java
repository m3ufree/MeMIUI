package com.mistyle.launcher;

import android.content.Context;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Scroller;

import java.util.List;

class PagesView extends ViewGroup {

    interface Listener {
        void onPageSelected(int index, int count);
    }

    private final Scroller scroller;
    private VelocityTracker velocityTracker;
    private Listener listener;
    private float lastX;
    private int currentPage;
    private boolean dragging;

    PagesView(Context context) {
        super(context);
        scroller = new Scroller(context);
    }

    void setListener(Listener listener) {
        this.listener = listener;
    }

    void setPages(List<View> pages) {
        removeAllViews();
        for (View page : pages) {
            addView(page);
        }
        currentPage = 0;
        scrollTo(0, 0);
        requestLayout();
        invalidate();
    }

    private int pageWidth() {
        return getWidth();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        setMeasuredDimension(width, height);
        int childWidthSpec = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY);
        int childHeightSpec = MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(childWidthSpec, childHeightSpec);
        }
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int width = right - left;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            child.layout(i * width, 0, (i + 1) * width, bottom - top);
        }
        if (scroller.isFinished()) {
            scrollTo(currentPage * width, getScrollY());
        }
    }

    @Override
    public boolean onTouchEvent(android.view.MotionEvent event) {
        if (getChildCount() == 0) {
            return false;
        }
        if (velocityTracker == null) {
            velocityTracker = VelocityTracker.obtain();
        }
        velocityTracker.addMovement(event);

        switch (event.getActionMasked()) {
            case android.view.MotionEvent.ACTION_DOWN:
                if (!scroller.isFinished()) {
                    scroller.abortAnimation();
                }
                lastX = event.getX();
                dragging = true;
                break;

            case android.view.MotionEvent.ACTION_MOVE: {
                float dx = lastX - event.getX();
                float next = getScrollX() + dx;
                int max = (getChildCount() - 1) * pageWidth();
                if (next < 0) {
                    dx += -next / 2f;
                } else if (next > max) {
                    dx -= (next - max) / 2f;
                }
                scrollBy((int) dx, 0);
                lastX = event.getX();
                break;
            }

            case android.view.MotionEvent.ACTION_UP:
            case android.view.MotionEvent.ACTION_CANCEL: {
                velocityTracker.computeCurrentVelocity(1000, 4000);
                float vx = velocityTracker.getXVelocity();
                int target = currentPage;
                float delta = getScrollX() - currentPage * pageWidth();
                if (Math.abs(vx) > 800) {
                    if (vx < 0) {
                        target = currentPage + 1;
                    } else if (vx > 0) {
                        target = currentPage - 1;
                    }
                } else if (Math.abs(delta) > pageWidth() / 3f) {
                    target = delta > 0 ? currentPage + 1 : currentPage - 1;
                }
                snapTo(target);
                if (velocityTracker != null) {
                    velocityTracker.recycle();
                    velocityTracker = null;
                }
                dragging = false;
                break;
            }
        }
        return true;
    }

    private void snapTo(int page) {
        if (page < 0) page = 0;
        if (page > getChildCount() - 1) page = getChildCount() - 1;
        currentPage = page;
        int targetX = page * pageWidth();
        int dx = targetX - getScrollX();
        if (dx != 0) {
            scroller.startScroll(getScrollX(), 0, dx, 0, 280);
            invalidate();
        }
        if (listener != null) {
            listener.onPageSelected(currentPage, getChildCount());
        }
    }

    @Override
    public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            scrollTo(scroller.getCurrX(), 0);
            postInvalidateOnAnimation();
        }
    }
}
