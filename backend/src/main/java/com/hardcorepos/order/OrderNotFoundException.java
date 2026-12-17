package com.hardcorepos.order;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// Spring turns this exception into a 404 Not Found answer
@ResponseStatus(HttpStatus.NOT_FOUND)
class OrderNotFoundException extends RuntimeException {

	OrderNotFoundException(UUID orderId) {
		super("There is no order " + orderId);
	}

}
