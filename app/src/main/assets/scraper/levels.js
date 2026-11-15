(() => [...document.querySelectorAll('a.player_card_link[href^="/card/"]')].map(link => {
  const text = link.innerText;
  const progress = text.match(/([\d,]+)\s*\/\s*([\d,]+)/);
  return {
    href: link.getAttribute('href'),
    name: link.querySelector('img')?.alt || '',
    level: Number(link.dataset.commonLevel),
    rarityId: Number(link.dataset.rarityId),
    current: progress ? Number(progress[1].replaceAll(',', '')) : 0,
    nextRequired: progress ? Number(progress[2].replaceAll(',', '')) : 0
  };
}))()
