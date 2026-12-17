package com.hardcorepos.order;

import com.hardcorepos.menu.MenuItem;
import com.hardcorepos.menu.MenuItemRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
class OrderService {

	/** created is false when the order had already been saved by an earlier send. */
	record CreateResult(OrderResponse order, boolean created) {
	}

	private final OrderRepository orderRepository;

	private final MenuItemRepository menuItemRepository;

	private final TransactionTemplate transactionTemplate;

	private final int maxQuantityPerLine;

	OrderService(OrderRepository orderRepository, MenuItemRepository menuItemRepository,
			TransactionTemplate transactionTemplate,
			@Value("${orders.max-quantity-per-line}") int maxQuantityPerLine) {
		this.orderRepository = orderRepository;
		this.menuItemRepository = menuItemRepository;
		this.transactionTemplate = transactionTemplate;
		this.maxQuantityPerLine = maxQuantityPerLine;
	}

	CreateResult create(NewOrderRequest request) {
		Optional<CreateResult> alreadySaved = findSaved(request);
		if (alreadySaved.isPresent()) {
			return alreadySaved.get();
		}
		try {
			return new CreateResult(insert(request), true);
		}
		catch (DataIntegrityViolationException failure) {
			// Another send of this order may have been saved between our check and our insert
			return findSaved(request).orElseThrow(() -> failure);
		}
	}

	List<OrderResponse> findByStatus(OrderStatus status) {
		return orderRepository.findByStatusOrderByCreatedAtAsc(status).stream().map(OrderResponse::from).toList();
	}

	OrderResponse markReady(UUID orderId) {
		return transactionTemplate.execute(transaction -> {
			CustomerOrder order = orderRepository.findById(orderId)
					.orElseThrow(() -> new OrderNotFoundException(orderId));
			// No save call: a loaded order's changes are written when the transaction ends
			order.markReady();
			return OrderResponse.from(order);
		});
	}

	private Optional<CreateResult> findSaved(NewOrderRequest request) {
		return transactionTemplate.execute(transaction -> orderRepository.findById(request.id()).map(saved -> {
			if (!hasSameContent(saved, request)) {
				throw new OrderConflictException(request.id());
			}
			return new CreateResult(OrderResponse.from(saved), false);
		}));
	}

	private OrderResponse insert(NewOrderRequest request) {
		return transactionTemplate.execute(transaction -> {
			List<OrderLine> lines = request.lines().stream().map(this::priceLine).toList();
			CustomerOrder order = new CustomerOrder(request.id(), request.ticketLabel(), request.tableNumber(), lines);
			return OrderResponse.from(orderRepository.saveAndFlush(order));
		});
	}

	private boolean hasSameContent(CustomerOrder saved, NewOrderRequest request) {
		List<NewOrderLine> savedLines = saved.getLines()
				.stream()
				.map(line -> new NewOrderLine(line.getMenuItemId(), line.getQuantity()))
				.toList();
		return saved.getTicketLabel().equals(request.ticketLabel())
				// Objects.equals also works when both table numbers are empty
				&& Objects.equals(saved.getTableNumber(), request.tableNumber())
				&& savedLines.equals(request.lines());
	}

	private OrderLine priceLine(NewOrderLine requested) {
		if (requested.quantity() > maxQuantityPerLine) {
			throw new QuantityTooHighException(maxQuantityPerLine);
		}
		// Only items that exist and are currently on the menu can be sold
		MenuItem menuItem = menuItemRepository.findById(requested.menuItemId())
				.filter(MenuItem::isActive)
				.orElseThrow(() -> new UnknownMenuItemException(requested.menuItemId()));
		return new OrderLine(menuItem, requested.quantity());
	}

}
