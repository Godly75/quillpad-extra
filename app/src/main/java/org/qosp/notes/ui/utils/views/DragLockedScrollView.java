package org.qosp.notes.ui.utils.views;

import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import androidx.core.widget.NestedScrollView;

/** Keeps the editor viewport stable while checklist groups change height. */
public class DragLockedScrollView extends NestedScrollView {
    public interface DragPointerListener {
        void onPointer(float rawY, int action);
    }

    private DragPointerListener dragPointerListener;
    private Integer lockedY;
    private int[] originalPadding;
    private int dragExtraPadding;
    private int originalFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS;

    public DragLockedScrollView(Context context) { super(context); }
    public DragLockedScrollView(Context context, AttributeSet attrs) { super(context, attrs); }
    public DragLockedScrollView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setDragPointerListener(DragPointerListener listener) {
        dragPointerListener = listener;
        requestDisallowInterceptTouchEvent(listener != null);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        return dragPointerListener == null && super.onInterceptTouchEvent(event);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (dragPointerListener != null) {
            dragPointerListener.onPointer(event.getRawY(), event.getActionMasked());
        }
        return super.dispatchTouchEvent(event);
    }

    /** Visible viewport in screen coordinates, matching MotionEvent.getRawY(). */
    public void getDragViewportOnScreen(Rect result) {
        int[] location = new int[2];
        getLocationOnScreen(location);
        result.set(location[0], location[1], location[0] + getWidth(), location[1] + getHeight());
        Rect window = new Rect();
        getWindowVisibleDisplayFrame(window);
        if (!result.intersect(window)) result.setEmpty();
    }

    /** Scroll only on behalf of the drag, keeping focus-driven scrolling locked. */
    public int scrollForDrag(int delta) {
        if (lockedY == null || delta == 0) return 0;
        View child = getChildAt(0);
        if (child == null) return 0;
        int maxY = Math.max(0, child.getHeight() - dragExtraPadding
            - getHeight() + getPaddingTop() + getPaddingBottom());
        int before = getScrollY();
        int target = Math.max(0, Math.min(maxY, before + delta));
        lockedY = target;
        super.scrollTo(getScrollX(), target);
        lockedY = getScrollY();
        return getScrollY() - before;
    }

    public int lockForDrag(View anchor) {
        int[] location = new int[2];
        anchor.getLocationInWindow(location);
        if (lockedY != null) return location[1];
        lockedY = getScrollY();
        originalFocusability = getDescendantFocusability();
        setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        View focused = findFocus();
        if (focused != null) focused.clearFocus();
        View child = getChildAt(0);
        if (child != null) {
            originalPadding = new int[] { child.getPaddingLeft(), child.getPaddingTop(),
                child.getPaddingRight(), child.getPaddingBottom() };
            dragExtraPadding = getHeight();
            child.setPadding(child.getPaddingLeft(), child.getPaddingTop(), child.getPaddingRight(),
                child.getPaddingBottom() + dragExtraPadding);
        }
        return location[1];
    }

    public void alignDragAnchor(View anchor, int desiredY) {
        if (lockedY == null || anchor == null || !anchor.isAttachedToWindow()) return;
        int[] location = new int[2];
        anchor.getLocationInWindow(location);
        // The drag helper translates the selected view while the layout settles.
        int layoutY = location[1] - Math.round(anchor.getTranslationY());
        int target = Math.max(0, getScrollY() + layoutY - desiredY);
        lockedY = target;
        super.scrollTo(getScrollX(), target);
        lockedY = getScrollY();
    }

    public void unlockDrag() {
        if (lockedY == null) return;
        View child = getChildAt(0);
        if (originalPadding != null && child != null) {
            child.setPadding(originalPadding[0], originalPadding[1], originalPadding[2], originalPadding[3]);
        }
        originalPadding = null;
        dragExtraPadding = 0;
        setDragPointerListener(null);
        lockedY = null;
        setDescendantFocusability(originalFocusability);
    }

    @Override public void scrollTo(int x, int y) { super.scrollTo(x, lockedY == null ? y : lockedY); }
    @Override protected void onOverScrolled(int x, int y, boolean clampedX, boolean clampedY) {
        super.onOverScrolled(x, lockedY == null ? y : lockedY, clampedX, clampedY);
    }
    @Override public void requestChildFocus(View child, View focused) {
        if (lockedY == null) super.requestChildFocus(child, focused);
    }
    @Override public boolean requestChildRectangleOnScreen(View child, Rect rectangle, boolean immediate) {
        return lockedY == null && super.requestChildRectangleOnScreen(child, rectangle, immediate);
    }
}
