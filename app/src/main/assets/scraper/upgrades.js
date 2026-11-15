(() => [...document.querySelectorAll('.ui.list')].map(list => {
  const link = list.querySelector(':scope > a.item[href^="/card/"]');
  if (!link) return null;
  const items = [...list.querySelectorAll(':scope > .item')]
    .map(item => item.innerText.trim());
  return {
    href: link.getAttribute('href'),
    missingToMax: Number((items[5] || '').replace(/\D/g, '')),
    totalCollected: Number((items[6] || '').replace(/\D/g, ''))
  };
}).filter(Boolean))()
