package com.x7x7x7x7.easyBagging;

import lombok.Data;

@Data
public class PriorityItem
{
	private final int itemId;
	private final String name;
	private int quantity;

	public PriorityItem(int itemId, String name, int quantity)
	{
		this.itemId = itemId;
		this.name = name;
		this.quantity = quantity;
	}
}
