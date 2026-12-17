package com.hardcorepos.order;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "customer_order")
class CustomerOrder implements Persistable<UUID> {

	@Id
	private UUID id;

	private String ticketLabel;

	private Integer tableNumber;

	@Enumerated(EnumType.STRING)
	private OrderStatus status;

	private Instant createdAt;

	// Saving or deleting an order does the same to its lines
	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "order_id", nullable = false, updatable = false)
	@OrderBy("id")
	private List<OrderLine> lines = new ArrayList<>();

	protected CustomerOrder() {
	}

	CustomerOrder(UUID id, String ticketLabel, Integer tableNumber, List<OrderLine> lines) {
		this.id = id;
		this.ticketLabel = ticketLabel;
		this.tableNumber = tableNumber;
		this.status = OrderStatus.NEW;
		this.createdAt = Instant.now();
		this.lines.addAll(lines);
	}

	// The till picks the id, so Spring cannot tell from the id whether an order is new.
	// Without this, saving a second order with the same id would overwrite the first.
	@Transient
	private boolean notYetSaved = true;

	@Override
	public boolean isNew() {
		return notYetSaved;
	}

	@PostLoad
	@PostPersist
	void markSaved() {
		notYetSaved = false;
	}

	void markReady() {
		status = OrderStatus.READY;
	}

	@Override
	public UUID getId() {
		return id;
	}

	String getTicketLabel() {
		return ticketLabel;
	}

	Integer getTableNumber() {
		return tableNumber;
	}

	OrderStatus getStatus() {
		return status;
	}

	Instant getCreatedAt() {
		return createdAt;
	}

	List<OrderLine> getLines() {
		return lines;
	}

}
