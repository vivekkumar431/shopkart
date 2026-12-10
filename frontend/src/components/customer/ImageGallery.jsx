import { useState } from 'react'
import { Package } from 'lucide-react'

export default function ImageGallery({
  images = [],
  name,
}) {

  const [selected, setSelected] = useState(0)

  const current = images[selected] || images[0]

  return (

    <div>

      <div className="aspect-square bg-slate-50
        border border-slate-200 rounded-2xl
        overflow-hidden">

        {current ? (

          <img
            src={current.image_url}
            alt={name}
            className="w-full h-full object-contain p-6"
          />

        ) : (

          <div className="h-full flex items-center
            justify-center">

            <Package
              size={100}
              className="text-slate-300"
            />

          </div>

        )}

      </div>

      <div className="flex gap-3 overflow-x-auto mt-4">

        {images.map((image, index) => (

          <button
            key={image.id}
            aria-label={`View product image ${index + 1}`}
            aria-pressed={selected === index}
            onClick={() => setSelected(index)}
            className={`w-20 h-20 shrink-0 rounded-lg
              border-2 overflow-hidden ${
                selected === index
                  ? 'border-blue-600'
                  : 'border-slate-200'
              }`}
          >

            <img
              src={image.image_url}
              alt={`${name} view ${index + 1}`}
              className="w-full h-full object-contain"
            />

          </button>

        ))}

      </div>

    </div>
  )
}