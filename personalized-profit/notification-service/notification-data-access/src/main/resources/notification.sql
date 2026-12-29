create table member_settings (
    member_id varchar primary key,
    subscribed boolean not null,
    discount_won bigint not null,
    minimum_won bigint not null,
    delivery_available boolean not null
);

create table opportunity (
    opportunity_id varchar primary key,
    buying_won bigint not null,
    selling_won bigint not null
);

create table quote_request (
    opportunity_id varchar references opportunity,
    member_id varchar references member_settings,
    discount_won bigint not null,
    request_order bigint generated always as identity,
    completed boolean not null default false,
    primary key (opportunity_id, member_id)
);

create table notification (
    opportunity_id varchar,
    member_id varchar,
    net_cost_won bigint,
    profit_won bigint,
    rejection varchar,
    minimum_won bigint not null,
    decision varchar not null,
    evaluated_at timestamp with time zone not null,
    primary key (opportunity_id, member_id),
    foreign key (opportunity_id, member_id) references quote_request,
    check ((rejection is null and net_cost_won is not null and profit_won is not null)
        or (rejection is not null and net_cost_won is null and profit_won is null))
);

create table delivery_outbox (
    opportunity_id varchar,
    member_id varchar,
    delivery_order bigint generated always as identity,
    delivered boolean not null default false,
    primary key (opportunity_id, member_id),
    foreign key (opportunity_id, member_id) references notification
);
