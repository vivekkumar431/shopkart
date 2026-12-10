const KEY = 'shopkart_guest_cart_v1'

export function readGuestCart() {

  try {

    const data = JSON.parse(
      localStorage.getItem(KEY) || 'null'
    )

    if (
      data &&
      typeof data.mergeId === 'string' &&
      Array.isArray(data.items)
    ) {

      return {
        mergeId: data.mergeId,
        items: data.items.filter(item =>
          Number.isSafeInteger(item.variantId) &&
          item.variantId > 0 &&
          Number.isInteger(item.quantity) &&
          item.quantity >= 1 &&
          item.quantity <= 10
        ).slice(0, 100),
      }
    }

  } catch {
    // Ignore malformed browser storage.
  }

  return {
    mergeId: crypto.randomUUID(),
    items: [],
  }
}

export function saveGuestCart(items) {

  const data = {
    mergeId: crypto.randomUUID(),
    items,
  }

  localStorage.setItem(
    KEY,
    JSON.stringify(data)
  )

  return data
}

export function clearGuestCart(mergeId) {

  const current = readGuestCart()

  if (current.mergeId === mergeId) {
    localStorage.removeItem(KEY)
  }
}