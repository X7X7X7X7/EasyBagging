package com.x7x7x7x7.easyBagging;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import javax.inject.Inject;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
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

	// Index of the row currently being dragged; -1 when idle
	private int dragIndex = -1;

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
		row.putClientProperty("itemId", item.getItemId());

		JLabel handleLabel = new JLabel("≡");
		handleLabel.setForeground(ColorScheme.MEDIUM_GRAY_COLOR);
		handleLabel.setFont(FontManager.getRunescapeSmallFont());
		handleLabel.setBorder(new EmptyBorder(0, 0, 0, 6));
		handleLabel.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));

		JLabel nameLabel = new JLabel(item.getName());
		nameLabel.setForeground(Color.WHITE);
		nameLabel.setFont(FontManager.getRunescapeSmallFont());

		JButton deleteButton = new JButton("×");
		deleteButton.setForeground(ColorScheme.MEDIUM_GRAY_COLOR);
		deleteButton.setBackground(null);
		deleteButton.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
		deleteButton.setFocusPainted(false);
		deleteButton.setContentAreaFilled(false);
		deleteButton.setBorderPainted(false);
		deleteButton.setFont(FontManager.getRunescapeSmallFont());
		deleteButton.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
		deleteButton.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseEntered(MouseEvent e)
			{
				deleteButton.setForeground(new Color(200, 80, 80));
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				deleteButton.setForeground(ColorScheme.MEDIUM_GRAY_COLOR);
			}
		});
		deleteButton.addActionListener(e -> plugin.removeItem(item.getItemId()));

		JPanel leftPanel = new JPanel(new BorderLayout());
		leftPanel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		leftPanel.add(handleLabel, BorderLayout.WEST);
		leftPanel.add(nameLabel, BorderLayout.CENTER);

		row.add(leftPanel, BorderLayout.CENTER);
		row.add(deleteButton, BorderLayout.EAST);

		DragHandler dragHandler = new DragHandler();
		for (Component c : new Component[]{row, leftPanel, handleLabel, nameLabel})
		{
			c.addMouseListener(dragHandler);
			c.addMouseMotionListener(dragHandler);
		}

		return row;
	}

	// Walk up from comp to find its direct-child-of-itemListPanel ancestor, then return its index.
	private int getRowIndex(Component comp)
	{
		Component c = comp;
		while (c != null && c.getParent() != itemListPanel)
		{
			c = c.getParent();
		}
		if (c == null)
		{
			return -1;
		}
		for (int i = 0; i < itemListPanel.getComponentCount(); i++)
		{
			if (itemListPanel.getComponent(i) == c)
			{
				return i;
			}
		}
		return -1;
	}

	private int getIndexForY(int panelY)
	{
		int count = itemListPanel.getComponentCount();
		for (int i = 0; i < count; i++)
		{
			Rectangle bounds = itemListPanel.getComponent(i).getBounds();
			if (panelY < bounds.y + bounds.height / 2)
			{
				return i;
			}
		}
		return count - 1;
	}

	private void commitOrder()
	{
		List<Integer> orderedIds = new ArrayList<>();
		for (int i = 0; i < itemListPanel.getComponentCount(); i++)
		{
			Component c = itemListPanel.getComponent(i);
			if (c instanceof JPanel)
			{
				Object id = ((JPanel) c).getClientProperty("itemId");
				if (id instanceof Integer)
				{
					orderedIds.add((Integer) id);
				}
			}
		}
		plugin.reorderItems(orderedIds);
	}

	private class DragHandler extends MouseAdapter
	{
		private boolean dragging = false;

		@Override
		public void mousePressed(MouseEvent e)
		{
			dragIndex = getRowIndex((Component) e.getSource());
			dragging = false;
		}

		@Override
		public void mouseDragged(MouseEvent e)
		{
			if (dragIndex < 0)
			{
				return;
			}
			dragging = true;
			int panelY = SwingUtilities.convertPoint((Component) e.getSource(), e.getPoint(), itemListPanel).y;
			int targetIndex = getIndexForY(panelY);
			if (targetIndex != dragIndex && targetIndex >= 0 && targetIndex < itemListPanel.getComponentCount())
			{
				Component comp = itemListPanel.getComponent(dragIndex);
				itemListPanel.remove(dragIndex);
				itemListPanel.add(comp, targetIndex);
				dragIndex = targetIndex;
				itemListPanel.revalidate();
				itemListPanel.repaint();
			}
		}

		@Override
		public void mouseReleased(MouseEvent e)
		{
			if (dragging)
			{
				commitOrder();
			}
			dragIndex = -1;
			dragging = false;
		}
	}
}
