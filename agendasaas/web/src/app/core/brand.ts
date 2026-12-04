/**
 * The brand of a company. The same rules as the backend (BrandRules): the colour is chosen by each company, so it is
 * checked before it is saved. White text on it and it as text on the page background must both reach WCAG AA (4,5).
 */
export const PAGE_BACKGROUND = '#F7F7F8';
export const DEFAULT_BRAND = { color: '#3A5BA0', radius: 8 } as const;
export const MIN_CONTRAST = 4.5;
export const MIN_RADIUS = 4;
export const MAX_RADIUS = 12;

const HEX = /^#[0-9A-Fa-f]{6}$/;

const channel = (value: number) => {
  const s = value / 255;
  return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
};

const luminance = (hex: string) => {
  const [r, g, b] = [1, 3, 5].map(i => channel(parseInt(hex.slice(i, i + 2), 16)));
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
};

/** WCAG contrast ratio between two #RRGGBB colours, from 1 to 21. */
export function contrast(a: string, b: string): number {
  const [la, lb] = [luminance(a), luminance(b)];
  return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
}

const comma = (n: number) => n.toFixed(2).replace('.', ',');

/** What is wrong with this brand, in words for the person who chose it; null when it can be saved. */
export function validateBrand(color: string, radius: number): string | null {
  if (!HEX.test(color)) return 'El color tiene que ser un código de seis cifras, como #3A5BA0.';
  const onWhite = contrast(color, '#FFFFFF');
  const onPage = contrast(color, PAGE_BACKGROUND);
  if (onWhite < MIN_CONTRAST || onPage < MIN_CONTRAST) {
    return `Ese color es demasiado claro para leerse: el contraste es ${comma(onWhite)} con texto blanco y ${comma(onPage)} sobre el fondo; hacen falta al menos 4,5 en los dos.`;
  }
  if (!Number.isInteger(radius) || radius < MIN_RADIUS || radius > MAX_RADIUS) return `Las esquinas van de ${MIN_RADIUS} a ${MAX_RADIUS} px.`;
  return null;
}
