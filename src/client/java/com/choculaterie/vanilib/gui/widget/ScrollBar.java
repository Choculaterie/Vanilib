package com.choculaterie.vanilib.gui.widget;

import com.choculaterie.vanilib.gui.theme.UITheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Renderable;
import com.mojang.blaze3d.platform.InputConstants;
import com.choculaterie.vanilib.util.MouseState;

public class ScrollBar implements Renderable {
    private static final int MIN_HANDLE_HEIGHT = 20;

    private final int x;
    private final int y;
    private final int height;
    private double scrollPercentage = 0.0;
    private double contentHeight = 0.0;
    private double visibleHeight = 0.0;
    private boolean isDragging = false;
    private double dragStartY = 0;
    private double dragStartScroll = 0;
    private boolean isHovered = false;
    private boolean wasMouseDown = false;

    public ScrollBar(int x, int y, int height) {
        this.x = x;
        this.y = y;
        this.height = height;
    }

    public void setScrollData(double contentHeight, double visibleHeight) {
        this.contentHeight = contentHeight;
        this.visibleHeight = visibleHeight;
    }

    public void setScrollPercentage(double percentage) {
        this.scrollPercentage = Math.max(0.0, Math.min(1.0, percentage));
    }

    public double getScrollPercentage() {
        return scrollPercentage;
    }

    public boolean isVisible() {
        return contentHeight > visibleHeight;
    }

    public boolean isDragging() {
        return isDragging;
    }

    private double getHandleHeight() {
        return Math.max(MIN_HANDLE_HEIGHT, (visibleHeight / contentHeight) * height);
    }

    private double getMaxHandleY() {
        return height - getHandleHeight();
    }

    private double getHandleY() {
        return y + (scrollPercentage * getMaxHandleY());
    }

    private boolean isMouseOverHandle(int mouseX, int mouseY) {
        double handleHeight = getHandleHeight();
        double handleY = getHandleY();
        return mouseX >= x && mouseX < x + UITheme.Dimensions.SCROLLBAR_WIDTH &&
                mouseY >= handleY && mouseY < handleY + handleHeight;
    }

    private boolean isMouseOverTrack(int mouseX, int mouseY) {
        return mouseX >= x && mouseX < x + UITheme.Dimensions.SCROLLBAR_WIDTH &&
                mouseY >= y && mouseY < y + height;
    }

    public boolean updateAndRender(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta, long windowHandle) {
        boolean isMouseDown = MouseState.isLeftDown();

        double handleHeight = getHandleHeight();
        double maxHandleY = getMaxHandleY();

        isHovered = isMouseOverHandle(mouseX, mouseY);
        boolean isOverTrack = isMouseOverTrack(mouseX, mouseY);
        boolean scrollChanged = false;

        if (isMouseDown && !wasMouseDown) {
            if (isHovered) {
                isDragging = true;
                dragStartY = mouseY;
                dragStartScroll = scrollPercentage;
            } else if (isOverTrack) {
                double clickPositionInTrack = mouseY - y - (handleHeight / 2);
                double newPercentage = Math.max(0.0, Math.min(1.0, clickPositionInTrack / maxHandleY));
                if (newPercentage != scrollPercentage) {
                    scrollPercentage = newPercentage;
                    scrollChanged = true;
                }
                isDragging = true;
                dragStartY = mouseY;
                dragStartScroll = scrollPercentage;
            }
        }

        if (isDragging && isMouseDown) {
            double deltaYMouse = mouseY - dragStartY;
            double deltaScroll = deltaYMouse / maxHandleY;
            double newPercentage = Math.max(0.0, Math.min(1.0, dragStartScroll + deltaScroll));
            if (newPercentage != scrollPercentage) {
                scrollPercentage = newPercentage;
                scrollChanged = true;
            }
        }

        if (!isMouseDown && isDragging) {
            isDragging = false;
        }

        wasMouseDown = isMouseDown;

        drawScrollBar(context, handleHeight);

        return scrollChanged;
    }

    private void drawScrollBar(GuiGraphicsExtractor context, double handleHeight) {
        if (!isVisible()) return;

        int w = UITheme.Dimensions.SCROLLBAR_WIDTH;
        int trackX = x + w / 2 - 1;
        context.fill(trackX, y, trackX + 2, y + height, UITheme.Colors.SCROLLBAR_BG);

        double handleY = getHandleY();
        boolean active = isHovered || isDragging;
        int handleColor = active ? UITheme.Colors.SCROLLBAR_THUMB_HOVER : UITheme.Colors.SCROLLBAR_THUMB;
        int thumbX1 = active ? x + 1 : trackX - 1;
        int thumbX2 = active ? x + w - 1 : trackX + 3;
        context.fill(thumbX1, (int) handleY, thumbX2, (int) (handleY + handleHeight), handleColor);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        int mouseX = context.mouseX();
        int mouseY = context.mouseY();
        isHovered = isMouseOverHandle(mouseX, mouseY);
        drawScrollBar(context, getHandleHeight());
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isVisible() || button != InputConstants.MOUSE_BUTTON_LEFT)
            return false;

        if (isMouseOverHandle((int) mouseX, (int) mouseY)) {
            isDragging = true;
            dragStartY = mouseY;
            dragStartScroll = scrollPercentage;
            return true;
        }

        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == InputConstants.MOUSE_BUTTON_LEFT && isDragging) {
            isDragging = false;
            return true;
        }
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (!isDragging)
            return false;

        double deltaYMouse = mouseY - dragStartY;
        double deltaScroll = deltaYMouse / getMaxHandleY();

        setScrollPercentage(dragStartScroll + deltaScroll);
        return true;
    }

    public int getWidth() {
        return UITheme.Dimensions.SCROLLBAR_WIDTH;
    }
}
