package com.hardcorepos.menu;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "menu_item")
public class MenuItem {

	// The database numbers new items itself
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	private String name;

	private int priceMinor;

	private boolean active;

	protected MenuItem() {
		// JPA creates objects through this constructor when it reads rows
	}

	public MenuItem(String name, int priceMinor) {
		this.name = name;
		this.priceMinor = priceMinor;
		this.active = true;
	}

	public Integer getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public int getPriceMinor() {
		return priceMinor;
	}

	public boolean isActive() {
		return active;
	}

}
