(() => ({
  name: document.querySelector('h1')?.textContent?.trim() || '',
  tag: document.querySelector('h2')?.textContent?.trim() || '',
  personalBest: Number(
    (document.body.innerText.match(/([\d,]+)\s*\/\s*[\d,]+\s*PB/) || [])[1]
      ?.replaceAll(',', '') || 0
  ),
  clanName: [...document.querySelectorAll('a[href^="/clan/"]')]
    .map(link => link.textContent.trim())
    .find(Boolean) || ''
}))()
