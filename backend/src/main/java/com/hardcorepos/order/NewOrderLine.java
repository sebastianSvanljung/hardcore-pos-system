package com.hardcorepos.order;

import jakarta.validation.constraints.Min;

// The highest quantity differs per restaurant, so OrderService checks that one
record NewOrderLine(int menuItemId, @Min(1) int quantity) {
}