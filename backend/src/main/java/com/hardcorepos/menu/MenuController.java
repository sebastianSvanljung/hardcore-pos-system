package com.hardcorepos.menu;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/menu-items")
class MenuController {

	/** What the till receives. Kept separate so database changes don't silently change the API. */
	record MenuItemResponse(int id, String name, int priceMinor) {
	}

	private final MenuItemRepository menuItemRepository;

	MenuController(MenuItemRepository menuItemRepository) {
		this.menuItemRepository = menuItemRepository;
	}

	@GetMapping
	List<MenuItemResponse> listActiveMenuItems() {
		return menuItemRepository.findByActiveTrueOrderById()
				.stream()
				.map(item -> new MenuItemResponse(item.getId(), item.getName(), item.getPriceMinor()))
				.toList();
	}

}
