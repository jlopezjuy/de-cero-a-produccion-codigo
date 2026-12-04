import { describe, expect, it } from 'vitest';
import { DEFAULT_BRAND, PAGE_BACKGROUND, contrast, validateBrand } from './brand';

// Same ratios as the backend (BrandRulesTest) and docs/entrega-03 §6: the two sides must agree.
describe('brand colour', () => {
  it('measures contrast with the WCAG formula', () => {
    expect(contrast('#FFFFFF', '#000000')).toBeCloseTo(21, 2);
    expect(contrast(DEFAULT_BRAND.color, '#FFFFFF')).toBeCloseTo(6.6, 2);
    expect(contrast(DEFAULT_BRAND.color, PAGE_BACKGROUND)).toBeCloseTo(6.16, 2);
  });

  it('accepts readable colours and the default', () => {
    expect(validateBrand('#3A5BA0', 8)).toBeNull();
    expect(validateBrand('#0b6e4f', 4)).toBeNull();
  });

  it('rejects a colour that is too light for white text, saying how far it is', () => {
    const problem = validateBrand('#FFD166', 8);
    expect(problem).toContain('4,5');
    expect(problem).toMatch(/\d,\d\d/);
  });

  it('rejects what is not six hexadecimal digits', () => {
    for (const bad of ['red', '3A5BA0', '#3A5BA', '#3A5BA0FF', '#GGGGGG', '']) {
      expect(validateBrand(bad, 8), bad).not.toBeNull();
    }
  });

  it('keeps the radius between 4 and 12', () => {
    expect(validateBrand('#3A5BA0', 4)).toBeNull();
    expect(validateBrand('#3A5BA0', 12)).toBeNull();
    expect(validateBrand('#3A5BA0', 3)).not.toBeNull();
    expect(validateBrand('#3A5BA0', 13)).not.toBeNull();
  });
});
