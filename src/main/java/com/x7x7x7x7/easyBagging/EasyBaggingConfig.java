package com.x7x7x7x7.easyBagging;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(EasyBaggingConfig.GROUP)
public interface EasyBaggingConfig extends Config
{
	String GROUP = "easybagging";

	@Alpha
	@ConfigItem(
		keyName = "highlightColor",
		name = "Highlight Color",
		description = "Color used to highlight priority ground items on the scene"
	)
	default Color highlightColor()
	{
		return new Color(0, 255, 0, 100);
	}

}
