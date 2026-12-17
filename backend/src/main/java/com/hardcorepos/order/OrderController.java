package com.hardcorepos.order;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
class OrderController {

	private final OrderService orderService;

	OrderController(OrderService orderService) {
		this.orderService = orderService;
	}

	@PostMapping
	ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody NewOrderRequest request) {
		OrderService.CreateResult result = orderService.create(request);
		HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
		return ResponseEntity.status(status).body(result.order());
	}

	// GET /api/orders?status=NEW
	@GetMapping
	List<OrderResponse> listOrders(@RequestParam OrderStatus status) {
		return orderService.findByStatus(status);
	}

	// POST /api/orders/{id}/ready
	@PostMapping("/{orderId}/ready")
	OrderResponse markReady(@PathVariable UUID orderId) {
		return orderService.markReady(orderId);
	}

}
