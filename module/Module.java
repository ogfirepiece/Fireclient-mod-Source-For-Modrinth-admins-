package com.fireclient.mod.client.module;

import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class Module {
	public final String id;
	public final String name;
	public final Set<String> tags;
	public final ItemLike icon;
	public final boolean implemented;
	final BooleanSupplier getter;
	final Consumer<Boolean> setter;

	public final List<Setting> options;

	Module(String id, String name, ItemLike icon, Set<String> tags, boolean implemented, BooleanSupplier getter,
		   Consumer<Boolean> setter, List<Setting> options) {
		this.id = id;
		this.name = name;
		this.icon = icon;
		this.tags = tags;
		this.implemented = implemented;
		this.getter = getter;
		this.setter = setter;
		this.options = options == null ? List.of() : options;
	}

	public String description() {
		return ModuleInfo.of(id);
	}

	public boolean enabled() {
		return implemented && getter.getAsBoolean();
	}

	public void toggle() {
		if (implemented) {
			setter.accept(!getter.getAsBoolean());
		}
	}
}
