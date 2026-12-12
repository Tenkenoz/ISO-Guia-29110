/// <reference types="node" />
import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'

const css = readFileSync('src/index.css', 'utf8')

function luminance(hex: string) {
  const rgb = [0, 2, 4].map((offset) => {
    const value = Number.parseInt(hex.slice(offset, offset + 2), 16) / 255
    return value <= 0.04045 ? value / 12.92 : ((value + 0.055) / 1.055) ** 2.4
  })
  return rgb[0] * 0.2126 + rgb[1] * 0.7152 + rgb[2] * 0.0722
}
function token(name: string) {
  const match = css.match(new RegExp(`--${name}:\\s*#([a-fA-F0-9]{6})`))
  if (!match) throw new Error(`Missing color token: ${name}`)
  return match[1]
}

describe('contraste de textos normales del diseño', () => {
  for (const foreground of ['color-body', 'color-mute']) {
    for (const background of ['color-canvas', 'color-canvas-soft']) {
      it(`${foreground} alcanza AA sobre ${background}`, () => {
        const [dark, light] = [luminance(token(foreground)), luminance(token(background))]
          .sort((a, b) => a - b)
        expect((light + 0.05) / (dark + 0.05)).toBeGreaterThanOrEqual(4.5)
      })
    }
  }
})
