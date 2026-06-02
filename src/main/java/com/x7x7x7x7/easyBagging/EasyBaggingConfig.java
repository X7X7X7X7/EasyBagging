package com.x7x7x7x7.easyBagging;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("example")
public interface EasyBaggingConfig extends Config
{
	@ConfigItem(
		keyName = "Enable",
		name = "Enable",
		description = "The message to show to the user when they login"
	)
	default String greeting()
	{
		return "Hello";
	}
}
