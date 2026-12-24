-- The day an order got its price, if the user knows it.
ALTER TABLE fund_orders ADD COLUMN executed_on DATE;
