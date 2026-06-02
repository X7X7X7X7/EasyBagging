package com.x7x7x7x7.easyBagging;

import lombok.Data;

@Data
public class PriorityItem
{
	private final int itemId;
	private final String name;

	public PriorityItem(int itemId, String name)
	{
		this.itemId = itemId;
		this.name = name;
	}
}
