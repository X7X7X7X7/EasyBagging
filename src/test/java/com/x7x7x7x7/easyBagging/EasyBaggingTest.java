package com.x7x7x7x7.easyBagging;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class EasyBaggingTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(EasyBaggingPlugin.class);
		RuneLite.main(args);
	}
}