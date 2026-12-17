package com.hardcorepos.order;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface OrderRepository extends JpaRepository<CustomerOrder, UUID> {

	// Spring writes the query from the method name. EntityGraph fetches the lines in the same query.
	@EntityGraph(attributePaths = "lines")
	List<CustomerOrder> findByStatusOrderByCreatedAtAsc(OrderStatus status);

}
