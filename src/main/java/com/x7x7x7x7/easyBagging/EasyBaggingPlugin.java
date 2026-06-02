package com.x7x7x7x7.easyBagging;

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.concurrent.ConcurrentHashMap;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.MenuEntry;
import net.runelite.api.TileItem;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.ItemDespawned;
import net.runelite.api.events.ItemSpawned;
import net.runelite.api.events.PostMenuSort;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
	name = "EasyBagging",
	description = "Prioritizes Looting Bag contents when picking up ground loot"
)
public class EasyBaggingPlugin extends Plugin
{
	static final String CONFIG_KEY_ITEMS = "priorityItems";

	@Inject private Client client;
	@Inject private ClientThread clientThread;
	@Inject private ClientToolbar clientToolbar;
	@Inject private ConfigManager configManager;
	@Inject private ItemManager itemManager;
	@Inject private OverlayManager overlayManager;
	@Inject private EasyBaggingConfig config;
	@Inject private EasyBaggingOverlay overlay;

	// Created fresh on each startUp() so the Swing component re-parents cleanly on re-enable
	private PriorityPanel panel;

	// Synchronized set — modified on client thread, read on render thread; always holds canonical (unnoted) IDs
	private final Set<Integer> priorityItemIds = Collections.synchronizedSet(new HashSet<>());
	// Synchronized map — preserves insertion order for display; keyed by canonical (unnoted) ID
	private final Map<Integer, PriorityItem> priorityItems = Collections.synchronizedMap(new LinkedHashMap<>());
	// Ground items by world tile; ConcurrentHashMap + newKeySet for safe cross-thread iteration
	final Map<WorldPoint, Set<Integer>> groundItems = new ConcurrentHashMap<>();
	// Maps any item ID (noted or unnoted) → its canonical unnoted ID; populated on client thread, read-safe from any thread
	private final Map<Integer, Integer> canonicalMap = new ConcurrentHashMap<>();

	private NavigationButton navButton;

	@Override
	protected void startUp()
	{
		panel = injector.getInstance(PriorityPanel.class);
		final BufferedImage icon = buildIcon();
		navButton = NavigationButton.builder()
			.tooltip("Loot Bag Priority")
			.icon(icon)
			.priority(5)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);
		overlayManager.add(overlay);
		loadSavedItems();
	}

	@Override
	protected void shutDown()
	{
		clientToolbar.removeNavigation(navButton);
		overlayManager.remove(overlay);
		groundItems.clear();
		priorityItemIds.clear();
		priorityItems.clear();
		canonicalMap.clear();
		panel = null;
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() != InventoryID.LOOTING_BAG)
		{
			return;
		}
		updateLootBagItems(event.getItemContainer());
	}

	@Subscribe
	public void onItemSpawned(ItemSpawned event)
	{
		TileItem item = event.getItem();
		WorldPoint loc = event.getTile().getWorldLocation();
		groundItems.computeIfAbsent(loc, k -> ConcurrentHashMap.newKeySet()).add(item.getId());
	}

	@Subscribe
	public void onItemDespawned(ItemDespawned event)
	{
		TileItem item = event.getItem();
		WorldPoint loc = event.getTile().getWorldLocation();
		Set<Integer> ids = groundItems.get(loc);
		if (ids != null)
		{
			ids.remove(item.getId());
			if (ids.isEmpty())
			{
				groundItems.remove(loc);
			}
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOADING)
		{
			groundItems.clear();
		}
	}

	@Subscribe
	public void onPostMenuSort(PostMenuSort event)
	{
		if (priorityItemIds.isEmpty())
		{
			return;
		}

		MenuEntry[] entries = client.getMenuEntries();
		if (entries.length == 0)
		{
			return;
		}

		boolean anyPriority = false;
		for (MenuEntry entry : entries)
		{
			if (isPriority(entry))
			{
				anyPriority = true;
				break;
			}
		}
		if (!anyPriority)
		{
			return;
		}

		// Stable sort by priority rank: rank 0 (top of panel) ends up at the highest index
		// (top of visual menu / default left-click). Non-priority entries sort to lower indices.
		Arrays.sort(entries, (a, b) ->
		{
			int ai = isPriority(a) ? getPriorityRank(a.getIdentifier()) : Integer.MAX_VALUE;
			int bi = isPriority(b) ? getPriorityRank(b.getIdentifier()) : Integer.MAX_VALUE;
			// Reversed: lower rank value → higher sort position → top of menu
			return Integer.compare(bi, ai);
		});
		client.setMenuEntries(entries);
	}

	boolean isPriority(MenuEntry entry)
	{
		return "Take".equals(entry.getOption()) && priorityItemIds.contains(canonicalize(entry.getIdentifier()));
	}

	boolean isPriorityId(int itemId)
	{
		return priorityItemIds.contains(canonicalize(itemId));
	}

	int getPriorityRank(int itemId)
	{
		int canonicalId = canonicalize(itemId);
		synchronized (priorityItems)
		{
			int rank = 0;
			for (int id : priorityItems.keySet())
			{
				if (id == canonicalId)
				{
					return rank;
				}
				rank++;
			}
		}
		return Integer.MAX_VALUE;
	}

	void clearPriorityList()
	{
		priorityItemIds.clear();
		priorityItems.clear();
		canonicalMap.clear();
		configManager.unsetConfiguration(EasyBaggingConfig.GROUP, CONFIG_KEY_ITEMS);
		panel.refresh();
	}

	// Safe to call from any thread — reads canonicalMap (ConcurrentHashMap)
	private int canonicalize(int itemId)
	{
		return canonicalMap.getOrDefault(itemId, itemId);
	}

	// Must only be called on the client thread
	private int toCanonicalId(int itemId)
	{
		ItemComposition comp = itemManager.getItemComposition(itemId);
		return comp.getNote() != -1 ? comp.getLinkedNoteId() : itemId;
	}

	void removeItem(int itemId)
	{
		priorityItemIds.remove(itemId);
		priorityItems.remove(itemId);
		saveItems();
		final PriorityPanel p = panel;
		if (p != null)
		{
			SwingUtilities.invokeLater(p::refresh);
		}
	}

	void reorderItems(List<Integer> orderedIds)
	{
		synchronized (priorityItems)
		{
			Map<Integer, PriorityItem> copy = new LinkedHashMap<>(priorityItems);
			priorityItems.clear();
			for (int id : orderedIds)
			{
				PriorityItem item = copy.get(id);
				if (item != null)
				{
					priorityItems.put(id, item);
				}
			}
		}
		saveItems();
	}

	Collection<PriorityItem> getPriorityItems()
	{
		synchronized (priorityItems)
		{
			return new ArrayList<>(priorityItems.values());
		}
	}

	private void updateLootBagItems(ItemContainer container)
	{
		boolean changed = false;
		for (Item item : container.getItems())
		{
			int id = item.getId();
			if (id <= 0 || priorityItemIds.contains(id))
			{
				continue;
			}
			priorityItemIds.add(id);
			String name = itemManager.getItemComposition(id).getName();
			priorityItems.put(id, new PriorityItem(id, name, item.getQuantity()));
			changed = true;
		}
		if (changed)
		{
			saveItems();
			final PriorityPanel p = panel;
			if (p != null)
			{
				SwingUtilities.invokeLater(p::refresh);
			}
		}
	}

	private void saveItems()
	{
		synchronized (priorityItems)
		{
			if (priorityItems.isEmpty())
			{
				configManager.unsetConfiguration(EasyBaggingConfig.GROUP, CONFIG_KEY_ITEMS);
				return;
			}
			StringJoiner joiner = new StringJoiner(",");
			for (int id : priorityItems.keySet())
			{
				joiner.add(String.valueOf(id));
			}
			configManager.setConfiguration(EasyBaggingConfig.GROUP, CONFIG_KEY_ITEMS, joiner.toString());
		}
	}

	// startUp() is called on the EDT — parse IDs here, defer getItemComposition to the client thread
	private void loadSavedItems()
	{
		String saved = configManager.getConfiguration(EasyBaggingConfig.GROUP, CONFIG_KEY_ITEMS);
		if (saved == null || saved.isEmpty())
		{
			return;
		}

		List<Integer> ids = new ArrayList<>();
		for (String part : saved.split(","))
		{
			try
			{
				ids.add(Integer.parseInt(part.trim()));
			}
			catch (NumberFormatException e)
			{
				log.debug("Skipping invalid saved item id: {}", part);
			}
		}

		if (ids.isEmpty())
		{
			return;
		}

		// Register IDs immediately so menu reordering and overlay work before names resolve
		priorityItemIds.addAll(ids);

		clientThread.invokeLater(() ->
		{
			for (int id : ids)
			{
				if (!priorityItems.containsKey(id))
				{
					String name = itemManager.getItemComposition(id).getName();
					priorityItems.put(id, new PriorityItem(id, name, 0));
				}
			}
			final PriorityPanel p = panel;
			if (p != null)
			{
				SwingUtilities.invokeLater(p::refresh);
			}
			return true;
		});
	}

	private static BufferedImage buildIcon()
	{
		BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		// Bag body
		g.setColor(new Color(139, 90, 43));
		g.fillRoundRect(2, 5, 12, 9, 4, 4);
		// Bag neck
		g.setColor(new Color(101, 67, 33));
		g.fillRoundRect(5, 3, 6, 3, 2, 2);
		// Highlight sheen
		g.setColor(new Color(200, 150, 80, 160));
		g.fillRoundRect(3, 6, 4, 3, 2, 2);
		g.dispose();
		return image;
	}

	@Provides
	EasyBaggingConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(EasyBaggingConfig.class);
	}
}
