import {
  ChevronLeft,
  ChevronRight,
} from 'lucide-react'

export default function Pagination({

  page,
  totalPages,
  onChange,

}) {

  if (totalPages <= 1) return null

  return (

    <nav
      aria-label="Product pagination"
      className="flex justify-center
        items-center gap-4 mt-10"
    >

      <button
        aria-label="Previous page"
        disabled={page === 0}
        onClick={() => onChange(page - 1)}
        className="btn-outline"
      >

        <ChevronLeft size={20} />

      </button>

      <span className="text-sm font-medium">

        Page {page + 1} of {totalPages}

      </span>

      <button
        aria-label="Next page"
        disabled={page + 1 >= totalPages}
        onClick={() => onChange(page + 1)}
        className="btn-outline"
      >

        <ChevronRight size={20} />

      </button>

    </nav>
  )
}