package com.hardcorepos.order;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
class QuantityTooHighException extends RuntimeException {

	QuantityTooHighException(int limit) {
		super("The most of one item per line is " + limit);
	}

}
