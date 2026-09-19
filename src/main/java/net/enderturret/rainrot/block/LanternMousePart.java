package net.enderturret.rainrot.block;

import net.minecraft.util.StringRepresentable;

public enum LanternMousePart implements StringRepresentable {

	HANGING_MOUSE("hanging_mouse"),
	TAIL("tail"),
	FLOOR_MOUSE("floor_mouse");

	public final String id;

	private LanternMousePart(String id) {
		this.id = id;
	}

	@Override
	public String getSerializedName() {
		return id;
	}
}