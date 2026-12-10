import {
  describe,
  it,
  expect,
} from 'vitest'

import {
  calculateDiscount,
  formatPrice,
} from './formatters'

describe('Product formatters', () => {

  it('calculates discount percentage', () => {

    expect(
      calculateDiscount(1000, 750)
    ).toBe(25)
  })

  it('returns zero for equal prices', () => {

    expect(
      calculateDiscount(500, 500)
    ).toBe(0)
  })

  it('handles missing prices', () => {

    expect(
      formatPrice(null)
    ).toBe('—')
  })

  it('formats Indian currency', () => {

    expect(
      formatPrice(1500)
    ).toContain('₹')
  })
})