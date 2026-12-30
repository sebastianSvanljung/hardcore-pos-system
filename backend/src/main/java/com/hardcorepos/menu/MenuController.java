package com.hardcorepos.menu;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

	@PostMapping
	ResponseEntity<MenuItemResponse> addMenuItem(@Valid @RequestBody NewMenuItemRequest request) {
		MenuItem saved = menuItemRepository.save(new MenuItem(request.name(), request.priceMinor()));
		MenuItemResponse body = new MenuItemResponse(saved.getId(), saved.getName(), saved.getPriceMinor());
		return ResponseEntity.status(HttpStatus.CREATED).body(body);




	}

}
