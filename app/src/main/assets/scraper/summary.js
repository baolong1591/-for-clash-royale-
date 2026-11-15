(() => {
  const tagElement = document.querySelector('h2');
  const tagRect = tagElement?.getBoundingClientRect();
  const clanName = [...document.querySelectorAll('a[href^="/clan/"]')]
    .filter(link => link.textContent.trim())
    .map(link => {
      const rect = link.getBoundingClientRect();
      const distance = tagRect
        ? Math.abs(rect.left - tagRect.left) + Math.abs(rect.top - tagRect.top)
        : 0;
      return { text: link.textContent.trim(), distance };
    })
    .sort((left, right) => left.distance - right.distance)[0]?.text || '';

  return {
    name: document.querySelector('h1')?.textContent?.trim() || '',
    tag: tagElement?.textContent?.trim() || '',
    personalBest: Number(
      (document.body.innerText.match(/([\d,]+)\s*\/\s*[\d,]+\s*PB/) || [])[1]
        ?.replaceAll(',', '') || 0
    ),
    clanName
  };
})()
