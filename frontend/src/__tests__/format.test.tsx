import { describe, expect, it } from 'vitest'
import { categoryName, money, percent, statusTone } from '../utils/format'

describe('financial formatting', () => {
  it('keeps five decimals for stored accrual display', () => {
    expect(money(172.60273)).toBe('172.60273')
    expect(money(134.25)).toBe('134.25')
  })

  it('renders applied rate as a percentage', () => {
    expect(percent('0.01001')).toBe('1.00100%')
    expect(percent(0)).toBe('0.00000%')
  })

  it('maps statuses to visual tones', () => {
    expect(statusTone('CREDIT')).toContain('emerald')
    expect(statusTone('NCI')).toContain('amber')
  })

  it('maps test case categories to business groups', () => {
    expect(categoryName('D')).toBe('Negative credit interest')
    expect(categoryName('E')).toBe('Operations & controls')
  })

  it('formats currency strings without losing precision', () => {
    expect(money('0.00001')).toBe('0.00001')
  })
})
