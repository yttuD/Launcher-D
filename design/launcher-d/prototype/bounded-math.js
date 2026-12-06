// Launcher-D L02-R2 Bounded Recursive-Descent Arithmetic Parser (NO eval, NO Function)
// Grammar:
//   Expr   := Term (('+' | '-') Term)*
//   Term   := Factor (('*' | '/') Factor)*
//   Factor := '-' Factor | '(' Expr ')' | NUMBER
// Bounds: length <= 32, depth <= 8, ops <= 10, |val| <= 1e9
// Whitespace separates tokens; "1 2" produces two adjacent NUMBER tokens -> rejected (null).

(function (root) {
  function tokenize(input) {
    if (typeof input !== 'string' || input.length === 0 || input.length > 32) return null;
    const tokens = [];
    let i = 0;
    while (i < input.length) {
      const ch = input[i];
      if (ch === ' ' || ch === '\t') { i++; continue; }
      if ('+-*/()'.includes(ch)) {
        tokens.push({ type: ch });
        i++;
        continue;
      }
      if ((ch >= '0' && ch <= '9') || ch === '.') {
        let start = i, dots = 0;
        while (i < input.length && ((input[i] >= '0' && input[i] <= '9') || input[i] === '.')) {
          if (input[i] === '.') dots++;
          i++;
        }
        const raw = input.slice(start, i);
        if (dots > 1 || raw === '.') return null;
        const num = Number(raw);
        if (!Number.isFinite(num) || Math.abs(num) > 1e9) return null;
        tokens.push({ type: 'NUM', value: num });
        continue;
      }
      return null;
    }
    return tokens.length ? tokens : null;
  }

  function evaluateBoundedMath(input) {
    const tokens = tokenize(input);
    if (!tokens) return null;
    let pos = 0, ops = 0;

    function peek() { return tokens[pos]; }
    function next() { return tokens[pos++]; }

    function parseExpr(depth) {
      if (depth > 8) throw new Error('depth');
      let val = parseTerm(depth + 1);
      while (peek() && (peek().type === '+' || peek().type === '-')) {
        if (++ops > 10) throw new Error('ops');
        const op = next().type;
        const rhs = parseTerm(depth + 1);
        val = op === '+' ? val + rhs : val - rhs;
        if (!Number.isFinite(val) || Math.abs(val) > 1e9) throw new Error('mag');
      }
      return val;
    }

    function parseTerm(depth) {
      if (depth > 8) throw new Error('depth');
      let val = parseFactor(depth + 1);
      while (peek() && (peek().type === '*' || peek().type === '/')) {
        if (++ops > 10) throw new Error('ops');
        const op = next().type;
        const rhs = parseFactor(depth + 1);
        if (op === '/' && rhs === 0) throw new Error('div0');
        val = op === '*' ? val * rhs : val / rhs;
        if (!Number.isFinite(val) || Math.abs(val) > 1e9) throw new Error('mag');
      }
      return val;
    }

    function parseFactor(depth) {
      if (depth > 8) throw new Error('depth');
      const t = peek();
      if (!t) throw new Error('eof');
      if (t.type === '-') {
        if (++ops > 10) throw new Error('ops');
        next();
        const v = -parseFactor(depth + 1);
        if (!Number.isFinite(v) || Math.abs(v) > 1e9) throw new Error('mag');
        return v;
      }
      if (t.type === '(') {
        next();
        const v = parseExpr(depth + 1);
        if (!peek() || peek().type !== ')') throw new Error('paren');
        next();
        return v;
      }
      if (t.type === 'NUM') {
        next();
        return t.value;
      }
      throw new Error('unexpected');
    }

    try {
      const result = parseExpr(0);
      if (pos !== tokens.length) return null;
      return Math.round(result * 1e6) / 1e6;
    } catch {
      return null;
    }
  }

  if (typeof module !== 'undefined' && module.exports) {
    module.exports = { evaluateBoundedMath };
  } else {
    root.evaluateBoundedMath = evaluateBoundedMath;
  }
})(typeof globalThis !== 'undefined' ? globalThis : window);
