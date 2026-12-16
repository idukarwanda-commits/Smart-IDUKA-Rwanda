DO $$
BEGIN
    IF to_regclass('public.products') IS NOT NULL THEN
        ALTER TABLE products
            ALTER COLUMN quantity TYPE numeric(19, 3) USING quantity::numeric,
            ALTER COLUMN low_stock_threshold TYPE numeric(19, 3) USING low_stock_threshold::numeric;
        ALTER TABLE products
            ADD COLUMN IF NOT EXISTS unit varchar(10) NOT NULL DEFAULT 'PIECE';
    END IF;

    IF to_regclass('public.sale_items') IS NOT NULL THEN
        ALTER TABLE sale_items
            ALTER COLUMN quantity TYPE numeric(19, 3) USING quantity::numeric;
    END IF;

    IF to_regclass('public.stock_movements') IS NOT NULL THEN
        ALTER TABLE stock_movements
            ALTER COLUMN quantity_change TYPE numeric(19, 3) USING quantity_change::numeric,
            ALTER COLUMN quantity_after TYPE numeric(19, 3) USING quantity_after::numeric;
    END IF;
END $$;
