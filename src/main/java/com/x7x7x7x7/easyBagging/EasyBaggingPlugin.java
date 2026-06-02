package com.x7x7x7x7.easyBagging;

import com.google.inject.Provides;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@Slf4j
@PluginDescriptor(
	name = "EasyBagging"
)
public class EasyBaggingPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private EasyBaggingConfig config;

	@Override
	protected void startUp() throws Exception
	{
		log.debug("EasyBagging started!");
	}

	@Override
	protected void shutDown() throws Exception
	{
		log.debug("EasyBagging stopped!");
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged gameStateChanged)
	{
		if (gameStateChanged.getGameState() == GameState.LOGGED_IN)
		{
			client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "EasyBagging says " + config.greeting(), null);
		}
	}

	@Provides
	EasyBaggingConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(EasyBaggingConfig.class);
	}
}
