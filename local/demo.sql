-- После создания схемы запустить из корня проекта:
-- docker compose -f local/docker-compose.yaml exec -T postgres psql -v ON_ERROR_STOP=1 -U investo_admin -d investo_db < local/demo.sql
do $$
declare
    demo_user uuid := gen_random_uuid();
    portfolio uuid := gen_random_uuid();
    account uuid := gen_random_uuid();
    sectors uuid := gen_random_uuid();
    strategy uuid := gen_random_uuid();
    banks uuid := gen_random_uuid();
    resources uuid := gen_random_uuid();
    oil uuid := gen_random_uuid();
    metals uuid := gen_random_uuid();
    core uuid := gen_random_uuid();
    reserve uuid := gen_random_uuid();
    government uuid := gen_random_uuid();
    protection uuid := gen_random_uuid();
    transport uuid := gen_random_uuid();
    corporate uuid := gen_random_uuid();
    asset record;
    market_name text;
    security_id bigint;
    listing bigint;
    deposit numeric := 200000;
begin
    insert into users (id, email, password_hash, first_name, default_currency, timezone, active,
                       created_date, last_modified_date)
    values (demo_user, 'user@example.test',
            'd3def2177b24069347ad0575277db662b4621de50b4c0383c4746ad3aae9f6222db6cd9322f4cba581aaf3dee6658b12',
            'Демо', 'RUB', 'Europe/Moscow', true, now(), now())
    on conflict (email) do nothing;

    if not found then
        raise notice 'Пользователь user@example.test уже существует. Демоданные пропущены.';
        return;
    end if;

    insert into portfolios (id, owner_id, name, main_currency, archived, created_date, last_modified_date)
    values (portfolio, demo_user, 'Российские акции и облигации', 'RUB', false, now(), now());

    insert into portfolio_accounts (id, portfolio_id, name, archived, created_date, last_modified_date)
    values (account, portfolio, 'Брокерский счёт', false, now(), now());

    insert into portfolio_categories (id, portfolio_id, name, created_date, last_modified_date)
    values (sectors, portfolio, 'По отраслям', now(), now()),
           (strategy, portfolio, 'По роли в портфеле', now(), now());

    insert into category_positions (category_id, id, parent_id, sort_index, name, target_share, tolerance)
    values (sectors, banks, null, 0, 'Банки', 0.30, 0.03),
           (sectors, resources, null, 1, 'Сырьё', 0.40, 0.03),
           (sectors, oil, resources, 2, 'Нефть', 0.70, 0.05),
           (sectors, metals, resources, 3, 'Металлы', 0.30, 0.05),
           (sectors, government, null, 4, 'Государственный сектор', 0.20, 0.03),
           (sectors, transport, null, 5, 'Транспорт', 0.10, 0.02),
           (strategy, core, null, 0, 'Основа', 0.45, 0.05),
           (strategy, reserve, null, 1, 'Дополнение', 0.25, 0.05),
           (strategy, protection, null, 2, 'Защитная часть', 0.20, 0.03),
           (strategy, corporate, null, 3, 'Корпоративные облигации', 0.10, 0.02);

    insert into portfolio_transactions (id, account_id, type, amount, currency, commission, tax,
                                        transaction_date, source, created_date, last_modified_date)
    values (gen_random_uuid(), account, 3, deposit, 'RUB', 0, 0, now() - interval '30 days', 'MANUAL', now(), now());

    -- Условные цены покупки и котировки для демонстрации без подключения к бирже.
    -- Цена покупки указана в рублях с НКД. Котировка облигаций — в процентах от номинала.
    for asset in
        select * from (values
            ('SBER', 'Сбербанк', 'TQBR', 1, 10, 100, 280, 300, null, null, banks, core, 0.55),
            ('LKOH', 'ЛУКОЙЛ', 'TQBR', 1, 1, 6, 6500, 7000, null, null, oil, core, 0.45),
            ('ROSN', 'Роснефть', 'TQBR', 1, 1, 40, 520, 500, null, null, oil, reserve, null),
            ('GMKN', 'Норникель', 'TQBR', 1, 10, 200, 150, 140, null, null, metals, reserve, null),
            ('SU26238RMFS4', 'ОФЗ 26238', 'TQOB', 2, 1, 20, 620, 62, 1000, 15, government, protection, 0.60),
            ('SU26240RMFS0', 'ОФЗ 26240', 'TQOB', 2, 1, 20, 750, 74, 1000, 20, government, protection, 0.40),
            ('RU000A10B115', 'РЖД 001Р-40R', 'TQCB', 2, 1, 10, 1020, 103, 1000, 10, transport, corporate, 0.50),
            ('RU000A10BTA6', 'РЖД 001Р-43R', 'TQCB', 2, 1, 10, 980, 99, 1000, 5, transport, corporate, 0.50)
        ) as data(ticker, name, board, kind, lot, qty, price, quote, face, accrued, sector, role_id, weight)
    loop
        market_name := case when asset.kind = 2 then 'bonds' else 'shares' end;

        select id, instrument_id into listing, security_id
        from instrument_listings
        where exchange = 'MOEX' and engine = 'stock' and market = market_name
          and board_id = asset.board and sec_id = asset.ticker;

        if listing is null then
            select id into security_id from instruments
            where ticker = asset.ticker and type = asset.kind and currency = 'RUB'
            order by active desc, id limit 1;

            if security_id is null then
                insert into instruments (ticker, name, type, currency, active, created_date, last_modified_date)
                values (asset.ticker, asset.name, asset.kind, 'RUB', true, now(), now())
                returning id into security_id;
            end if;

            insert into instrument_listings (instrument_id, exchange, sec_id, engine, market, board_id,
                                             trading_currency, lot_size, is_primary, active, created_date, last_modified_date)
            values (security_id, 'MOEX', asset.ticker, 'stock', market_name, asset.board, 'RUB', asset.lot,
                    true, true, now(), now())
            returning id into listing;
        end if;

        if asset.kind = 2 then
            insert into bond_details (instrument_id, initial_face_value, current_face_value, face_currency,
                                      amortizable, perpetual, created_date, last_modified_date)
            values (security_id, asset.face, asset.face, 'RUB', false, false, now(), now())
            on conflict (instrument_id) do nothing;
        end if;

        insert into instrument_quotes (listing_id, last_price, face_value, accrued_interest,
                                       quote_time, created_date, last_modified_date)
        select listing, asset.quote, asset.face, asset.accrued, now(), now(), now()
        where not exists (
            select from instrument_quotes q join instrument_listings l on l.id = q.listing_id
            where l.instrument_id = security_id and l.active and q.last_price is not null
        )
        on conflict (listing_id) do nothing;

        insert into portfolio_transactions (id, account_id, instrument_id, type, quantity, price, amount, currency,
                                            commission, tax, transaction_date, source, created_date, last_modified_date)
        values (gen_random_uuid(), account, security_id, 1, asset.qty, asset.price, asset.qty * asset.price, 'RUB',
                0, 0, now() - interval '20 days', 'MANUAL', now(), now());

        insert into portfolio_assets (id, account_id, instrument_id, quantity, average_purchase_price,
                                      cost_basis, version, created_date, last_modified_date)
        values (gen_random_uuid(), account, security_id, asset.qty, asset.price, asset.qty * asset.price, 0, now(), now());

        insert into category_instruments (category_id, position_id, instrument_id, target_share)
        values (sectors, asset.sector, security_id, null),
               (strategy, asset.role_id, security_id, asset.weight);
    end loop;

    insert into portfolio_cash_balances (id, account_id, currency, balance, version, created_date, last_modified_date)
    select gen_random_uuid(), account, 'RUB', deposit - sum(amount), 0, now(), now()
    from portfolio_transactions where account_id = account and type = 1;
end $$;
