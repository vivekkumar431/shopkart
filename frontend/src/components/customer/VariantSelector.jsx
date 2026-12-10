export default function VariantSelector({

  variants,
  selected,
  onChange,

}) {

  const sizes = [
    ...new Set(variants.map(v => v.size)),
  ]

  const colors = [
    ...new Set(variants.map(v => v.color)),
  ]

  const selectSize = (size) => {

    const variant =

      variants.find(v =>
        v.size === size
        && v.color === selected?.color
        && v.available_stock > 0
      )

      || variants.find(v =>
        v.size === size && v.available_stock > 0
      )

      || variants.find(v =>
        v.size === size
        && v.color === selected?.color
      )

      || variants.find(v => v.size === size)

    onChange(variant)
  }

  const selectColor = (color) => {

    const variant =

      variants.find(v =>
        v.color === color
        && v.size === selected?.size
      )

    if (variant) onChange(variant)
  }

  return (

    <div className="space-y-6">

      <div>

        <h3 className="font-semibold mb-3">

          Size: {selected?.size}

        </h3>

        <div className="flex flex-wrap gap-3">

          {sizes.map(size => (

            <button
              key={size}
              aria-pressed={selected?.size === size}
              onClick={() => selectSize(size)}
              className={`min-w-12 px-4 py-3 rounded-lg
                border font-medium ${
                  selected?.size === size
                    ? 'border-blue-600 bg-blue-50 text-blue-600'
                    : 'border-slate-300'
                }`}
            >

              {size}

            </button>

          ))}

        </div>

      </div>

      <div>

        <h3 className="font-semibold mb-3">

          Color: {selected?.color}

        </h3>

        <div className="flex flex-wrap gap-3">

          {colors.map(color => {

            const variant = variants.find(v =>
              v.color === color
              && v.size === selected?.size
            )

            return (

              <button
                key={color}
                disabled={!variant}
                aria-pressed={selected?.color === color}
                onClick={() => selectColor(color)}
                className={`px-4 py-3 rounded-lg border
                  disabled:opacity-40 ${
                    selected?.color === color
                      ? 'border-blue-600 bg-blue-50 text-blue-600'
                      : 'border-slate-300'
                  }`}
              >

                {color}

                {variant?.available_stock === 0 && (

                  <span className="block text-xs">

                    Out of stock

                  </span>

                )}

              </button>

            )
          })}

        </div>

      </div>

    </div>
  )
}