package com.choculaterie.vanilib.gui.screen;

import com.choculaterie.vanilib.gui.theme.ButtonStyle;
import com.choculaterie.vanilib.gui.theme.UIDraw;
import com.choculaterie.vanilib.gui.theme.UIIcon;
import com.choculaterie.vanilib.gui.theme.UITheme;
import com.choculaterie.vanilib.gui.widget.CustomButton;
import com.choculaterie.vanilib.gui.widget.ScrollBar;
import com.choculaterie.vanilib.gui.widget.ToastManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;

public class DirectoryPickerScreen extends Screen {
	private long lastClickTime = 0;
	private int lastClickedIndex = -1;
	private static final long DOUBLE_CLICK_MS = 250;
	private static final int PADDING = 10;
	private static final int BUTTON_HEIGHT = 21;
	private static final int ITEM_HEIGHT = 25;
	private static final int SCROLLBAR_WIDTH = 8;
	private static final int SCROLLBAR_PADDING = 2;

	private final Screen parentScreen;
	private final File baseDirectory;
	private final Consumer<String> onPathSelected;
	private File currentDirectory;
	private final List<File> directories = new ArrayList<>();
	private int scrollOffset = 0;
	private ScrollBar scrollBar;
	private int selectedIndex = -1;
	private ToastManager toastManager;

	public DirectoryPickerScreen(Screen parentScreen, File startDirectory, File baseDirectory, Consumer<String> onPathSelected) {
		super(Component.literal("Select Directory"));
		this.parentScreen = parentScreen;
		this.baseDirectory = baseDirectory;
		this.onPathSelected = onPathSelected;

		File parentDir = startDirectory.getParentFile();
		this.currentDirectory = (parentDir != null && parentDir.exists()) ? parentDir : startDirectory;

		loadDirectories();
	}

	private int getListY() {
		return PADDING * 4 + BUTTON_HEIGHT + 10;
	}

	private int getListHeight() {
		return this.height - getListY() - BUTTON_HEIGHT - PADDING * 2;
	}

	private int getListRightEdge() {
		return this.width - PADDING - SCROLLBAR_WIDTH - SCROLLBAR_PADDING;
	}

	private int getMaxVisibleItems() {
		return getListHeight() / ITEM_HEIGHT;
	}

	private int getMaxScroll() {
		int contentHeight = directories.size() * ITEM_HEIGHT;
		int listHeight = getListHeight();
		return contentHeight <= listHeight ? 0 : directories.size() - listHeight / ITEM_HEIGHT;
	}

	@Override
	protected void init() {
		super.init();

		int savedScrollOffset = scrollOffset;
		int savedSelectedIndex = selectedIndex;

		if (this.minecraft != null) {
			toastManager = new ToastManager(this.minecraft);
		}

		boolean isCompact = this.width < 400;
		boolean isVeryCompact = this.width < 300;

		int upButtonWidth = isVeryCompact ? 30 : (isCompact ? 45 : 60);
		int selectButtonWidth = isVeryCompact ? 100 : (isCompact ? 150 : 200);
		String upLabel = isVeryCompact ? "" : "Up";
		String selectLabel = isVeryCompact ? "Select" : (isCompact ? "Select Folder" : "Select This Folder");

		this.addRenderableWidget(new CustomButton(PADDING, PADDING, BUTTON_HEIGHT, BUTTON_HEIGHT,
			Component.empty(), button -> onClose()).setIcon(UIIcon.ARROW_LEFT));

		this.addRenderableWidget(new CustomButton(PADDING + BUTTON_HEIGHT + UITheme.Dimensions.HEADER_BUTTON_GAP, PADDING, upButtonWidth, BUTTON_HEIGHT,
			Component.literal(upLabel), button -> goUpDirectory()).setIcon(UIIcon.CHEVRON_UP));

		int listY = getListY();
		int listHeight = getListHeight();
		int listBottom = listY + listHeight;
		int selectButtonY = listBottom + (this.height - listBottom - BUTTON_HEIGHT) / 2;

		this.addRenderableWidget(new CustomButton(this.width / 2 - selectButtonWidth / 2, selectButtonY,
			selectButtonWidth, BUTTON_HEIGHT, Component.literal(selectLabel), button -> selectCurrentDirectory())
			.setStyle(ButtonStyle.PRIMARY));

		scrollBar = new ScrollBar(this.width - PADDING - SCROLLBAR_WIDTH, listY, listHeight);
		scrollBar.setScrollData(directories.size() * ITEM_HEIGHT, listHeight);

		int maxScroll = getMaxScroll();
		if (maxScroll > 0) {
			scrollOffset = Math.min(savedScrollOffset, maxScroll);
			scrollBar.setScrollPercentage((double) scrollOffset / maxScroll);
		} else {
			scrollOffset = 0;
			scrollBar.setScrollPercentage(0.0);
		}
		selectedIndex = savedSelectedIndex;
	}

	private void loadDirectories() {
		directories.clear();
		selectedIndex = -1;

		if (currentDirectory != null && currentDirectory.exists()) {
			File[] files = currentDirectory.listFiles(File::isDirectory);
			if (files != null) {
				Arrays.sort(files, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
				directories.addAll(Arrays.asList(files));
			}
		}

		if (scrollBar != null) {
			scrollBar.setScrollData(directories.size() * ITEM_HEIGHT, getListHeight());
		}
	}

	private void goUpDirectory() {
		if (currentDirectory != null) {
			File parent = currentDirectory.getParentFile();
			if (parent != null && parent.exists()) {
				currentDirectory = parent;
				loadDirectories();
				scrollOffset = 0;
			}
		}
	}

	private void selectCurrentDirectory() {
		File directoryToSelect = (selectedIndex >= 0 && selectedIndex < directories.size())
			? directories.get(selectedIndex)
			: currentDirectory;

		if (directoryToSelect != null) {
			String relativePath = getRelativePath(baseDirectory, directoryToSelect);
			if (toastManager != null) {
				toastManager.showSuccess("Directory selected!");
			}
			onPathSelected.accept(relativePath);
			onClose();
		}
	}

	private String getRelativePath(File base, File target) {
		try {
			String basePath = base.getCanonicalPath();
			String targetPath = target.getCanonicalPath();

			if (targetPath.startsWith(basePath)) {
				String relative = targetPath.substring(basePath.length());
				if (relative.startsWith(File.separator)) {
					relative = relative.substring(1);
				}
				return relative.isEmpty() ? "." : relative;
			}
			return targetPath;
		} catch (Exception e) {
			return target.getAbsolutePath();
		}
	}

	@Override
	public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
		context.fill(0, 0, this.width, this.height, UITheme.Colors.BACKGROUND);
	}

	@Override
	public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);

		String currentPath = currentDirectory != null ? currentDirectory.getAbsolutePath() : "";
		UIDraw.text(context, "Current:", PADDING, PADDING * 3 + BUTTON_HEIGHT, UITheme.Colors.TEXT_MUTED);
		int pathX = PADDING + this.font.width("Current: ");
		UIDraw.text(context, UIDraw.ellipsize(currentPath, this.width - pathX - PADDING), pathX, PADDING * 3 + BUTTON_HEIGHT, UITheme.Colors.TEXT_PRIMARY);

		int listY = getListY();
		int listHeight = getListHeight();
		int maxVisibleItems = getMaxVisibleItems();
		int listRightEdge = getListRightEdge();
		boolean scrollBarShowing = scrollBar != null && scrollBar.isVisible();
		int panelRight = scrollBarShowing ? listRightEdge : this.width - PADDING;

		UIDraw.panel(context, PADDING, listY, panelRight, listY + listHeight, UITheme.Colors.FIELD_BG, UITheme.Colors.FIELD_BORDER);
		context.enableScissor(PADDING, listY, panelRight, listY + listHeight);

		for (int i = scrollOffset; i < Math.min(directories.size(), scrollOffset + maxVisibleItems); i++) {
			File dir = directories.get(i);
			int itemY = listY + (i - scrollOffset) * ITEM_HEIGHT;

			boolean isHovered = mouseX >= PADDING && mouseX < listRightEdge && mouseY >= itemY && mouseY < itemY + ITEM_HEIGHT;
			boolean isSelected = i == selectedIndex;

			int rowX1 = PADDING + 1;
			int rowX2 = panelRight - 1;
			if (isSelected) {
				context.fill(rowX1, itemY, rowX2, itemY + ITEM_HEIGHT, UITheme.Colors.SURFACE_SELECTED);
				context.fill(rowX1, itemY, rowX1 + 2, itemY + ITEM_HEIGHT, UITheme.Colors.ACCENT);
			} else if (isHovered) {
				context.fill(rowX1, itemY, rowX2, itemY + ITEM_HEIGHT, UITheme.Colors.SURFACE_HOVER);
			}
			int rowColor = isSelected ? UITheme.Colors.TEXT_HIGHLIGHT : (isHovered ? UITheme.Colors.TEXT_PRIMARY : UITheme.Colors.TEXT_SUBTITLE);
			int rowTextY = itemY + (ITEM_HEIGHT - UITheme.Typography.CAP_HEIGHT) / 2;
			UIIcon.FOLDER.drawOnText(context, PADDING + 7, rowTextY, isSelected ? UITheme.Colors.ACCENT : UITheme.Colors.TEXT_MUTED);
			UIDraw.text(context, UIDraw.ellipsize(dir.getName(), rowX2 - PADDING - 30), PADDING + 7 + UIIcon.SIZE + 4, rowTextY, rowColor);
		}

		context.disableScissor();

		if (scrollBar != null && scrollBar.isVisible() && this.minecraft != null) {
			boolean scrollChanged = scrollBar.updateAndRender(context, mouseX, mouseY, delta, Minecraft.getInstance().getWindow().getWindow());
			if (scrollChanged) {
				int maxScroll = getMaxScroll();
				scrollOffset = (int) (scrollBar.getScrollPercentage() * maxScroll);
			}
		}

		if (toastManager != null) {
			toastManager.render(context, delta, mouseX, mouseY);
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (super.mouseClicked(mouseX, mouseY, button)) {
			return true;
		}

		int listY = getListY();
		int listHeight = getListHeight();
		int listRightEdge = getListRightEdge();

		if (mouseX >= PADDING && mouseX < listRightEdge && mouseY >= listY && mouseY < listY + listHeight) {
			int clickedIndex = scrollOffset + (int) ((mouseY - listY) / ITEM_HEIGHT);
			if (clickedIndex >= 0 && clickedIndex < directories.size() && button == InputConstants.MOUSE_BUTTON_LEFT) {
				long now = net.minecraft.Util.getMillis();
				boolean doubled = clickedIndex == lastClickedIndex && now - lastClickTime <= DOUBLE_CLICK_MS;
				lastClickedIndex = clickedIndex;
				lastClickTime = now;
				if (clickedIndex == selectedIndex && doubled) {
					currentDirectory = directories.get(clickedIndex);
					loadDirectories();
					scrollOffset = 0;
				} else {
					selectedIndex = clickedIndex;
				}
				return true;
			}
		}

		return false;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		int maxScroll = getMaxScroll();
		scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) verticalAmount));
		if (scrollBar != null && maxScroll > 0) {
			scrollBar.setScrollPercentage((double) scrollOffset / maxScroll);
		}
		return true;
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.setScreen(parentScreen);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
