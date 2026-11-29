-- Esquema base do Catraca (TASK-FND-003; data-model.md, ADR-003, CHG-002).
-- Migration publicada na main nunca é editada: correções entram em uma nova versão.
-- Ocupação, receita e indicadores são calculados a partir de tickets; não há contadores.

create table users (
    id            uuid        primary key,
    email         text        not null,
    password_hash text        not null,
    name          text        not null,
    role          text        not null,
    created_at    timestamptz not null default now(),
    constraint users_email_key unique (email),
    constraint users_email_lowercase_check check (email = lower(email)),
    constraint users_role_check check (role in ('participant', 'organizer'))
);

create table events (
    id           uuid        primary key,
    organizer_id uuid        not null references users (id),
    name         text        not null,
    venue        text        not null,
    starts_at    timestamptz not null,
    capacity     integer     not null,
    price_cents  bigint      not null,
    status       text        not null default 'draft',
    published_at timestamptz,
    cancelled_at timestamptz,
    created_at   timestamptz not null default now(),
    updated_at   timestamptz not null default now(),
    constraint events_capacity_check check (capacity >= 1),
    constraint events_price_check check (price_cents > 0),
    constraint events_status_check check (status in ('draft', 'published', 'cancelled')),
    constraint events_cancelled_at_check check ((status = 'cancelled') = (cancelled_at is not null))
);

create index events_organizer_idx on events (organizer_id);
create index events_status_starts_at_idx on events (status, starts_at);

create table partner_credentials (
    id       uuid    primary key,
    name     text    not null,
    key_hash text    not null,
    active   boolean not null default true,
    constraint partner_credentials_name_key unique (name),
    constraint partner_credentials_key_hash_key unique (key_hash)
);

create table tickets (
    id                uuid        primary key,
    code              text        not null,
    event_id          uuid        not null references events (id),
    participant_id    uuid        references users (id),
    partner_id        uuid        references partner_credentials (id),
    channel           text        not null,
    price_cents       bigint      not null,
    buyer_email       text,
    status            text        not null,
    checked_in        boolean     not null default false,
    checked_in_at     timestamptz,
    created_at        timestamptz not null default now(),
    status_changed_at timestamptz not null default now(),
    constraint tickets_code_key unique (code),
    constraint tickets_status_check
        check (status in ('pending', 'confirmed', 'declined', 'cancelled', 'refunded')),
    constraint tickets_channel_check check (channel in ('storefront', 'partner')),
    constraint tickets_channel_owner_check check (
        (channel = 'storefront' and participant_id is not null and partner_id is null)
        or (channel = 'partner' and partner_id is not null and participant_id is null)),
    constraint tickets_partner_buyer_check check (channel <> 'partner' or buyer_email is not null),
    constraint tickets_price_check check (price_cents > 0),
    constraint tickets_checked_in_at_check check (checked_in = (checked_in_at is not null)),
    -- Check-in só acontece em ingresso confirmado; depois o evento ainda pode ser cancelado.
    constraint tickets_checked_in_status_check
        check (not checked_in or status in ('confirmed', 'refunded', 'cancelled'))
);

create index tickets_event_status_idx on tickets (event_id, status);
create index tickets_participant_idx on tickets (participant_id, created_at desc);

create table payment_jobs (
    ticket_id         uuid        primary key references tickets (id),
    card_last4        char(4)     not null,
    simulated_outcome text        not null,
    due_at            timestamptz not null,
    state             text        not null default 'scheduled',
    attempts          integer     not null default 0,
    processed_at      timestamptz,
    result_note       text,
    constraint payment_jobs_last4_check check (card_last4 ~ '^[0-9]{4}$'),
    constraint payment_jobs_outcome_check check (simulated_outcome in ('approved', 'declined')),
    constraint payment_jobs_state_check check (state in ('scheduled', 'done'))
);

create index payment_jobs_due_idx on payment_jobs (due_at) where state = 'scheduled';
