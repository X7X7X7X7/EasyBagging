package com.x7x7x7x7.easyBagging;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.Collection;
import javax.inject.Inject;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

public class PriorityPanel extends PluginPanel
{
	@Inject
	private EasyBaggingPlugin plugin;

	private final JPanel itemListPanel = new JPanel();
	private final JLabel emptyLabel = new JLabel("<html><center>Open your Looting Bag<br>to populate this list.</center></html>");

	public PriorityPanel()
	{
		super(false);
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		JLabel title = new JLabel("Loot Bag Priorities");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		title.setBorder(new EmptyBorder(10, 10, 8, 10));

		itemListPanel.setLayout(new BoxLayout(itemListPanel, BoxLayout.Y_AXIS));
		itemListPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
		itemListPanel.setBorder(new EmptyBorder(0, 5, 5, 5));

		emptyLabel.setForeground(Color.GRAY);
		emptyLabel.setFont(FontManager.getRunescapeSmallFont());
		emptyLabel.setBorder(new EmptyBorder(10, 5, 5, 5));
		emptyLabel.setHorizontalAlignment(JLabel.CENTER);

		JScrollPane scrollPane = new JScrollPane(itemListPanel);
		scrollPane.setBackground(ColorScheme.DARK_GRAY_COLOR);
		scrollPane.setBorder(BorderFactory.createEmptyBorder());
		scrollPane.getViewport().setBackground(ColorScheme.DARK_GRAY_COLOR);

		JButton clearButton = new JButton("Clear Priority List");
		clearButton.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		clearButton.setForeground(Color.WHITE);
		clearButton.setFocusPainted(false);
		clearButton.addActionListener(e -> plugin.clearPriorityList());

		JPanel bottomPanel = new JPanel(new BorderLayout());
		bottomPanel.setBackground(ColorScheme.DARK_GRAY_COLOR);
		bottomPanel.setBorder(new EmptyBorder(5, 10, 10, 10));
		bottomPanel.add(clearButton, BorderLayout.CENTER);

		add(title, BorderLayout.NORTH);
		add(scrollPane, BorderLayout.CENTER);
		add(bottomPanel, BorderLayout.SOUTH);
	}

	void refresh()
	{
		itemListPanel.removeAll();

		Collection<PriorityItem> items = plugin.getPriorityItems();
		if (items.isEmpty())
		{
			itemListPanel.add(emptyLabel);
		}
		else
		{
			for (PriorityItem item : items)
			{
				itemListPanel.add(buildItemRow(item));
			}
		}

		itemListPanel.revalidate();
		itemListPanel.repaint();
	}

	private JPanel buildItemRow(PriorityItem item)
	{
		JPanel row = new JPanel(new BorderLayout());
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(BorderFactory.createCompoundBorder(
			new EmptyBorder(1, 0, 1, 0),
			new EmptyBorder(6, 8, 6, 8)
		));
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));

		JLabel nameLabel = new JLabel(item.getName());
		nameLabel.setForeground(Color.WHITE);
		nameLabel.setFont(FontManager.getRunescapeSmallFont());
		row.add(nameLabel, BorderLayout.CENTER);

		return row;
	}
}
