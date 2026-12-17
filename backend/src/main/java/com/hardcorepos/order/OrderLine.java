package com.hardcorepos.order;

import com.hardcorepos.menu.MenuItem;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "order_line")
class OrderLine {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private int menuItemId;

	private String itemName;

	private int unitPriceMinor;

	private int quantity;

	protected OrderLine() {
	}

	OrderLine(MenuItem menuItem, int quantity) {
		this.menuItemId = menuItem.getId();
		this.itemName = menuItem.getName();
		this.unitPriceMinor = menuItem.getPriceMinor();
		this.quantity = quantity;
	}

	int getMenuItemId() {
		return menuItemId;
	}

	String getItemName() {
		return itemName;
	}

	int getUnitPriceMinor() {
		return unitPriceMinor;
	}

	int getQuantity() {
		return quantity;
	}

}
