-- Prices are whole cents: 350 means 3.50
create table menu_item (
    id          integer primary key,
    name        text    not null,
    price_minor integer not null check (price_minor >= 0),
    active      boolean not null default true
);

insert into menu_item (id, name, price_minor) values
    (1, 'Latte', 350),
    (2, 'Cappuccino', 320),
    (3, 'Tea', 250),
    (4, 'Muffin', 250);
