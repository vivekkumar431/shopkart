import { formatPrice } from '../../utils/formatters'

export default function OrderSummary({
  quote,
  subtotal = 0,
  children,
}) {

  return (

    <aside className="border border-slate-200
      rounded-xl p-6 bg-white space-y-5">

      <h2 className="text-xl font-bold">
        Order Summary
      </h2>

      <div className="flex justify-between">
        <span>Subtotal</span>
        <strong>
          {formatPrice(quote?.subtotal ?? subtotal)}
        </strong>
      </div>

      {quote && (

        <>

          <div className="flex justify-between">
            <span>Discount</span>
            <span className="text-green-600">
              -{formatPrice(quote.discount)}
            </span>
          </div>

          <div className="flex justify-between">
            <span>GST included</span>
            <span>{formatPrice(quote.gstAmount)}</span>
          </div>

          <div className="flex justify-between">
            <span>Shipping</span>
            <span>
              {Number(quote.shippingCharge) === 0
                ? 'FREE'
                : formatPrice(quote.shippingCharge)}
            </span>
          </div>

          <div className="border-t pt-4 flex
            justify-between text-xl font-bold">

            <span>Total</span>

            <span>
              {formatPrice(quote.totalAmount)}
            </span>

          </div>

        </>

      )}

      {!quote && (

        <p className="text-sm text-slate-500">
          Discounts, tax breakdown and shipping
          will be calculated at checkout.
        </p>

      )}

      {children}

    </aside>
  )
}