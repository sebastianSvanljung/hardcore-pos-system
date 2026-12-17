package com.hardcorepos.order;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

record OrderResponse(UUID id, String ticketLabel, Integer tableNumber, OrderStatus status, Instant createdAt,
		int totalMinor, List<Line> lines) {

	record Line(int menuItemId, String itemName, int unitPriceMinor, int quantity) {
	}

	static OrderResponse from(CustomerOrder order) {
		List<Line> lines = order.getLines()
				.stream()
				.map(line -> new Line(line.getMenuItemId(), line.getItemName(), line.getUnitPriceMinor(),
						line.getQuantity()))
				.toList();
		int totalMinor = lines.stream().mapToInt(line -> line.unitPriceMinor() * line.quantity()).sum();
		return new OrderResponse(order.getId(), order.getTicketLabel(), order.getTableNumber(), order.getStatus(),
				order.getCreatedAt(), totalMinor, lines);
	}

}
