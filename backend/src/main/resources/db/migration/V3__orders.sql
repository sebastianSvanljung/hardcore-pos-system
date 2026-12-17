create table customer_order (
    id           uuid        primary key,
    ticket_label text        not null,
    status       text        not null,
    created_at   timestamptz not null
);

create table order_line (
    id               bigint  generated always as identity primary key,
    order_id         uuid    not null references customer_order (id) on delete cascade,
    menu_item_id     integer not null references menu_item (id),
    -- name and price are copied at the moment of sale, so later menu changes keep history intact
    item_name        text    not null,
    unit_price_minor integer not null,
    -- the upper limit differs per restaurant, so the server checks it
    quantity         integer not null check (quantity >= 1)
);
