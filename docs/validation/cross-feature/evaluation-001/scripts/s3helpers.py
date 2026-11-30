import cx, threading
from cx import S
def sess(email, tag): s = S(tag); s.login(email); return s
def dsub(d): return {k: d[k] for k in ('confirmed', 'pending', 'checkIns', 'availableSeats', 'revenueCents', 'refunded')}
class Watch:
    """Leitor concorrente do painel (7.37): cada resposta é um snapshot; invariantes internos dele."""
    def __init__(self, eid, cap, price):
        self.eid, self.cap, self.price, self.n, self.bad, self.stop = eid, cap, price, 0, [], False
        self.s = sess(cx.ORG_A, 'A-watch'); self.t = threading.Thread(target=self.run); self.t.start()
    def run(self):
        while not self.stop:
            c, d = cx.dash(self.s, self.eid)
            if c != 200: self.bad.append(('http', c)); continue
            self.n += 1; occ = d['confirmed'] + d['pending']
            ok = occ <= self.cap and d['checkIns'] <= d['confirmed'] and d['availableSeats'] >= 0 \
                 and (self.price is None or d['revenueCents'] == d['confirmed'] * self.price) \
                 and (d['availableSeats'] == 0 or self.price is None or d['availableSeats'] == self.cap - occ)
            if not ok: self.bad.append(d)
    def end(self): self.stop = True; self.t.join(); return self.n, self.bad
