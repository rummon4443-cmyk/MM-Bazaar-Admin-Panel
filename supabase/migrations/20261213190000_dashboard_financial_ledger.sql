-- Authoritative dashboard financial totals from delivered own-product orders and supplier COD ledgers.
-- Supplier remittances are cash received against an existing receivable, not additional sales.
create or replace function public.admin_get_dashboard_financial_summary()
returns jsonb
language plpgsql
stable
security definer
set search_path = public, private, pg_temp
as $$
declare
  v_result jsonb;
  v_today date := (now() at time zone 'Asia/Dhaka')::date;
  v_month date := date_trunc('month', (now() at time zone 'Asia/Dhaka'))::date;
begin
  if not private.can_manage_orders() then
    raise exception 'অনুমতি নেই';
  end if;

  with delivered_orders as (
    select o.*
    from public.orders o
    where o.status in ('delivered', 'completed')
      and coalesce(o.refund_status, '') <> 'approved'
  ),
  own_items as (
    select
      o.id as order_id,
      (o.created_at at time zone 'Asia/Dhaka')::date as order_day,
      date_trunc('month', o.created_at at time zone 'Asia/Dhaka')::date as order_month,
      coalesce(nullif(item->>'price', '')::numeric, 0) * coalesce(nullif(item->>'qty', '')::numeric, 0) as line_sales,
      coalesce(nullif(item->>'purchasePrice', '')::numeric, pr.purchase_price, 0)
        * coalesce(nullif(item->>'qty', '')::numeric, 0) as line_cost
    from delivered_orders o
    cross join lateral jsonb_array_elements(coalesce(o.items, '[]'::jsonb)) item
    join public.products pr on pr.id = item->>'id'
    where coalesce(pr.supplier_id, 'own') = 'own'
  ),
  own_totals as (
    select
      coalesce(sum(line_sales), 0) as sales,
      coalesce(sum(line_cost), 0) as cogs,
      coalesce(sum(line_sales) filter (where order_day = v_today), 0) as today_sales,
      coalesce(sum(line_sales) filter (where order_month = v_month), 0) as month_sales,
      count(distinct order_id) filter (where order_day = v_today) as today_orders,
      count(distinct order_id) filter (where order_month = v_month) as month_orders
    from own_items
  ),
  supplier_totals as (
    select
      coalesce(sum(collected_amount), 0) as collected,
      coalesce(sum(product_cost), 0) as product_cost,
      coalesce(sum(delivery_cost), 0) as delivery_cost,
      coalesce(sum(other_deductions), 0) as other_deductions,
      count(distinct order_id) filter (
        where (created_at at time zone 'Asia/Dhaka')::date = v_today
      ) as today_orders,
      coalesce(sum(collected_amount) filter (
        where (created_at at time zone 'Asia/Dhaka')::date = v_today
      ), 0) as today_sales,
      coalesce(sum(collected_amount) filter (
        where date_trunc('month', created_at at time zone 'Asia/Dhaka')::date = v_month
      ), 0) as month_sales,
      count(distinct order_id) filter (
        where date_trunc('month', created_at at time zone 'Asia/Dhaka')::date = v_month
      ) as month_orders
    from public.supplier_cod_settlements
  ),
  supplier_cash as (
    select
      coalesce((select sum(amount) from public.supplier_remittances), 0) as remitted,
      coalesce((select sum(delta_amount) from public.supplier_settlement_adjustments), 0) as adjustments
  ),
  expense_totals as (
    select
      coalesce(sum(amount), 0) as other_expenses
    from public.expenses
  ),
  order_counts as (
    select
      count(*) as total_orders,
      count(*) filter (where status = 'pending') as pending_orders,
      count(*) filter (where status in ('delivered', 'completed')
        and coalesce(refund_status, '') <> 'approved') as delivered_orders,
      count(*) filter (where status = 'cancelled') as cancelled_orders,
      count(*) filter (where status = 'refunded' or coalesce(refund_status, '') = 'approved') as refunded_orders
    from public.orders
  ),
  combined as (
    select
      own_totals.*,
      supplier_totals.collected,
      supplier_totals.product_cost as supplier_product_cost,
      supplier_totals.delivery_cost as supplier_delivery_cost,
      supplier_totals.other_deductions as supplier_other_deductions,
      supplier_totals.today_orders as supplier_today_orders,
      supplier_totals.today_sales as supplier_today_sales,
      supplier_totals.month_sales as supplier_month_sales,
      supplier_totals.month_orders as supplier_month_orders,
      supplier_cash.remitted,
      supplier_cash.adjustments,
      expense_totals.other_expenses,
      order_counts.*
    from own_totals
    cross join supplier_totals
    cross join supplier_cash
    cross join expense_totals
    cross join order_counts
  )
  select jsonb_build_object(
    'own_sales', sales,
    'own_cogs', cogs,
    'supplier_collected', collected,
    'supplier_product_cost', supplier_product_cost,
    'supplier_delivery_cost', supplier_delivery_cost,
    'supplier_other_deductions', supplier_other_deductions,
    'supplier_remitted', remitted,
    'supplier_adjustments', adjustments,
    'supplier_due', collected - supplier_product_cost - supplier_delivery_cost
      - supplier_other_deductions + adjustments - remitted,
    'other_expenses_total', other_expenses,
    'total_sales', sales + collected,
    'gross_profit', (sales - cogs) + (collected - supplier_product_cost
      - supplier_delivery_cost - supplier_other_deductions),
    'total_expenses', cogs + supplier_product_cost + supplier_delivery_cost
      + supplier_other_deductions + other_expenses,
    'net_profit', (sales - cogs) + (collected - supplier_product_cost
      - supplier_delivery_cost - supplier_other_deductions) - other_expenses,
    'total_orders', total_orders,
    'pending_orders', pending_orders,
    'delivered_orders', delivered_orders,
    'cancelled_orders', cancelled_orders,
    'refunded_orders', refunded_orders,
    'today_orders', today_orders + supplier_today_orders,
    'today_sales', today_sales + supplier_today_sales,
    'month_orders', month_orders + supplier_month_orders,
    'month_sales', month_sales + supplier_month_sales
  ) into v_result
  from combined;

  return v_result;
end;
$$;

revoke all on function public.admin_get_dashboard_financial_summary() from public;
grant execute on function public.admin_get_dashboard_financial_summary() to authenticated;
