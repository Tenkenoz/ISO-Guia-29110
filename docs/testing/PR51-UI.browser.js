async (page) => {
  // Run with Playwright MCP browser_run_code_unsafe(filename=absolutePath).
  // Start frontend dev or preview at 127.0.0.1:4175 first.
  const qa = await page.context().newPage()
  const errors = []
  qa.on('pageerror', error => errors.push(error.message))
  try {
    // These are explicit UI test fixtures, NOT a real backend integration.
    await qa.route('**/api/v1/**', route => {
      const path = new URL(route.request().url()).pathname
      if (path.endsWith('/auth/refresh')) return route.fulfill({ json: {
        accessToken: 'qa-token', tokenType: 'Bearer', expiresIn: 900,
      } })
      if (path.endsWith('/auth/me')) return route.fulfill({ json: {
        id: 1, fullName: 'Usuario de prueba', email: 'qa@example.invalid', role: 'ADMINISTRADOR',
      } })
      if (path.endsWith('/organizations')) return route.fulfill({ json: {
        content: [], totalElements: 0, totalPages: 0, page: 0, size: 20,
      } })
      return route.fulfill({ status: 404, json: { detail: 'No fixture defined' } })
    })
    const results = []
    for (const width of [320, 375, 390, 768, 1440]) {
      await qa.setViewportSize({ width, height: 812 })
      await qa.goto('http://127.0.0.1:4175/organizaciones')
      await qa.locator('.topbar-actions').waitFor()
      const result = await qa.evaluate(() => {
        const brand = document.querySelector('.brand-copy').getBoundingClientRect()
        const actions = document.querySelector('.topbar-actions').getBoundingClientRect()
        return {
          width: innerWidth,
          headerPass: brand.right <= actions.left || brand.bottom <= actions.top,
          searchHeight: document.querySelector('.org-search-field').getBoundingClientRect().height,
          overflow: document.documentElement.scrollWidth > document.documentElement.clientWidth,
        }
      })
      results.push(result)
    }
    const passed = results.every(result => result.headerPass && result.searchHeight < 100 && !result.overflow)
      && errors.length === 0
    if (!passed) throw new Error(JSON.stringify({ results, errors }))
    return { passed, results, errors, backend: 'UI fixtures only' }
  } finally {
    await qa.close()
  }
}
