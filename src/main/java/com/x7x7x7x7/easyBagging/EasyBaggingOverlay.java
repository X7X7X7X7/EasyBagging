package com.x7x7x7x7.easyBagging;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Stroke;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

public class EasyBaggingOverlay extends Overlay
{
	private final Client client;
	private final EasyBaggingPlugin plugin;
	private final EasyBaggingConfig config;

	@Inject
	public EasyBaggingOverlay(Client client, EasyBaggingPlugin plugin, EasyBaggingConfig config)
	{
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		for (WorldPoint worldPoint : plugin.groundItems.keySet())
		{
			if (!hasPriorityItem(worldPoint))
			{
				continue;
			}

			LocalPoint localPoint = LocalPoint.fromWorld(client, worldPoint);
			if (localPoint == null)
			{
				continue;
			}

			Polygon poly = Perspective.getCanvasTilePoly(client, localPoint);
			if (poly == null)
			{
				continue;
			}

			Color color = config.highlightColor();
			Stroke originalStroke = graphics.getStroke();
			graphics.setStroke(new BasicStroke(2));
			graphics.setColor(color);
			graphics.draw(poly);
			graphics.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha() / 2));
			graphics.fill(poly);
			graphics.setStroke(originalStroke);
		}
		return null;
	}

	private boolean hasPriorityItem(WorldPoint point)
	{
		Set<Integer> ids = plugin.groundItems.get(point);
		if (ids == null)
		{
			return false;
		}
		for (int id : ids)
		{
			if (plugin.isPriorityId(id))
			{
				return true;
			}
		}
		return false;
	}
}
