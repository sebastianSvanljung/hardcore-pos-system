package com.hardcorepos.menu;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MenuItemRepository extends JpaRepository<MenuItem, Integer> {

	// Spring builds the query from the name: where active = true, order by id
	List<MenuItem> findByActiveTrueOrderById();

}
