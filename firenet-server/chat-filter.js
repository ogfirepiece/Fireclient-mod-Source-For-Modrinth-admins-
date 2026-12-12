// Chat filter for FireNet: blocks slurs and swearing (Finnish + English), also tricks like n1gger, ne.ek.eri, neeeekeri.
// Same lists as the FireClient mod's ChatFilter.java.
const SUBSTR = ["neekeri","faggot","fuck","bitch","asshole","retard","kusipaa","perkele","saatana","vittu","vitun","huora","mulkku","runkkari","kyrpa","lutka","paskaa","bullshit"];
const PREFIX = ["tyhm","typer","idiot","aalio","hintti","huor","paska","mamu","ryss","whor","slut","bastard","cunt","narttu","neeker"];
const WORDS = new Set(["nigger","niggers","niggas","nigas","nigers","dick","dicks","fag","fags","hintti","homo","homot","kys","negru","niga","niger","perse","pillu","shit","shits","shitty"]);

const normalize = (s) => String(s).toLowerCase().normalize('NFD').replace(/\p{M}+/gu, '')
  .replace(/[0]/g, 'o').replace(/[1!|]/g, 'i').replace(/3/g, 'e').replace(/[4@]/g, 'a').replace(/[5$]/g, 's').replace(/[7+]/g, 't');
const collapse = (s) => s.replace(/(.)\1+/g, '$1');
const SUB = SUBSTR.map(w => collapse(normalize(w)));
const PRE = PREFIX.map(w => collapse(normalize(w)));
const WRD = new Set([...WORDS].map(w => collapse(normalize(w))));

// returns the offending word, or null if the text is fine
export function blockedWord(text) {
  const norm = normalize(text || '');
  let squashed = '';
  for (const token of norm.split(/[^a-z]+/)) {
    if (!token) continue;
    squashed += token;
    const c = collapse(token);
    if (WRD.has(c)) return token;
    if (PRE.some(p => c.startsWith(p))) return token;
    if (SUB.some(s => c.includes(s))) return token;
  }
  const all = collapse(squashed);
  const hit = SUB.find(s => s.length >= 6 && all.includes(s));
  return hit || null;
}
