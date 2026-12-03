package com.choculaterie.vanilib.util;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class MouseState {

	public static boolean isButtonDown(int button) {
		if (button < InputConstants.MOUSE_BUTTON_LEFT || button > GLFW.GLFW_MOUSE_BUTTON_LAST) {
			return false;
		}
		long window = Minecraft.getInstance().getWindow().getWindow();
		return GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS;
	}

	public static boolean isLeftDown() {
		return isButtonDown(InputConstants.MOUSE_BUTTON_LEFT);
	}

	private MouseState() {}
}
