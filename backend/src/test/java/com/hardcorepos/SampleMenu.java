package com.hardcorepos;

import org.springframework.jdbc.core.JdbcTemplate;

public final class SampleMenu {

  private SampleMenu() {}

  public static void reset(JdbcTemplate jdbcTemplate) {
    jdbcTemplate.update("delete from customer_order");
    jdbcTemplate.update("delete from menu_item");
    jdbcTemplate.update(
      """
      insert into menu_item (id, name, price_minor) values
      (1, 'Latte', 380), (2, 'Cappuccino', 320), (3, 'Tea', 250), (4, 'Muffin', 250)
      """
    );

    jdbcTemplate.queryForObject(
      "select setval(pg_get_serial_sequence('menu_item', 'id'), 4)",
      Long.class
    );
  }
}
