(() => {
  const lines = (document.body?.innerText || '')
    .split('\n')
    .map(line => line.trim())
    .filter(Boolean);

  const gamesHeading = lines.findIndex(line =>
    /^(游戏总数|總遊戲數|游戏数|games total|total games|games played)$/i.test(line)
  );
  const totalGames = gamesHeading >= 0
    ? (
        lines[gamesHeading].split('\t').slice(1).join('\t').trim()
        || lines.slice(gamesHeading + 1, gamesHeading + 5)
          .find(line => /^\d[\d,]*$/.test(line))
        || ''
      )
    : '';

  const playTimeHeading = lines.findIndex(line =>
    /^(最少游戏时间|最少遊戲時間|minimum play time|minimum playtime|minimum time spent playing)$/i.test(line)
  );
  let totalPlayTime = '';
  if (playTimeHeading >= 0) {
    const totalLine = lines.slice(playTimeHeading + 1, playTimeHeading + 8).find(line =>
      /^(总|總|total)(?:\t|$)/i.test(line)
    );
    if (totalLine) {
      totalPlayTime = totalLine.split('\t').slice(1).join('\t').trim()
        || lines.slice(
          lines.indexOf(totalLine) + 1,
          lines.indexOf(totalLine) + 5,
        ).find(line => /\d/.test(line))
        || '';
    }
  }

  return { totalPlayTime, totalGames };
})()
