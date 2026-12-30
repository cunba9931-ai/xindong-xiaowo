#!/usr/bin/env python3
# 自建同步服务器：仅用Python标准库，数据存本机SQLite，不发第三方。
import json, sqlite3, secrets, string, time, os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
DB=os.path.join(os.path.dirname(__file__),'data.db')
def db():
    c=sqlite3.connect(DB); c.row_factory=sqlite3.Row; return c
def init():
    c=db(); c.executescript('''
    CREATE TABLE IF NOT EXISTS pairs(id TEXT PRIMARY KEY, code TEXT UNIQUE, created INT);
    CREATE TABLE IF NOT EXISTS users(token TEXT PRIMARY KEY, pair_id TEXT, name TEXT, status TEXT, updated INT);
    CREATE TABLE IF NOT EXISTS msgs(id INTEGER PRIMARY KEY AUTOINCREMENT, pair_id TEXT, sender TEXT, kind TEXT, body TEXT, ts INT);
    CREATE TABLE IF NOT EXISTS screen(pair_id TEXT PRIMARY KEY, requester TEXT, state TEXT, frame TEXT, ts INT);
    CREATE TABLE IF NOT EXISTS control(pair_id TEXT PRIMARY KEY, requester TEXT, action TEXT, pkg TEXT, state TEXT, ts INT, pin_hash TEXT DEFAULT '');
    CREATE TABLE IF NOT EXISTS remote(id INTEGER PRIMARY KEY AUTOINCREMENT, pair_id TEXT, requester TEXT, action TEXT, x REAL, y REAL, x2 REAL, y2 REAL, dur INT, ts INT);
    ''')
    cols=[r[1] for r in c.execute('PRAGMA table_info(control)')]
    if 'pin_hash' not in cols: c.execute("ALTER TABLE control ADD COLUMN pin_hash TEXT DEFAULT ''")
    c.commit(); c.close()
init()
class H(BaseHTTPRequestHandler):
    def log_message(self,*a): pass
    def send_j(self,obj,code=200):
        b=json.dumps(obj).encode(); self.send_response(code)
        self.send_header('Content-Type','application/json'); self.send_header('Content-Length',str(len(b))); self.end_headers(); self.wfile.write(b)
    def body(self):
        n=int(self.headers.get('Content-Length',0)); return json.loads(self.rfile.read(n) or b'{}')
    def user(self,c):
        t=self.headers.get('Authorization','').replace('Bearer ','')
        return c.execute('SELECT * FROM users WHERE token=?',(t,)).fetchone()
    def do_POST(self):
        try: d=self.body()
        except Exception: return self.send_j({'error':'bad json'},400)
        c=db(); p=self.path
        if p=='/api/create':
            code=''.join(secrets.choice(string.digits) for _ in range(6)); pid=secrets.token_hex(8); tok=secrets.token_hex(24)
            c.execute('INSERT INTO pairs VALUES(?,?,?)',(pid,code,int(time.time())))
            c.execute('INSERT INTO users VALUES(?,?,?,?,?)',(tok,pid,d.get('name','我'),'{}',int(time.time()))); c.commit()
            return self.send_j({'token':tok,'code':code})
        if p=='/api/join':
            row=c.execute('SELECT * FROM pairs WHERE code=?',(str(d.get('code','')),)).fetchone()
            if not row: return self.send_j({'error':'配对码不对'},404)
            n=c.execute('SELECT COUNT(*) n FROM users WHERE pair_id=?',(row['id'],)).fetchone()['n']
            if n>=2: return self.send_j({'error':'已配满两人'},409)
            tok=secrets.token_hex(24)
            c.execute('INSERT INTO users VALUES(?,?,?,?,?)',(tok,row['id'],d.get('name','TA'),'{}',int(time.time()))); c.commit()
            return self.send_j({'token':tok,'code':row['code']})
        u=self.user(c)
        if not u: return self.send_j({'error':'未配对'},401)
        pid=u['pair_id']
        if p=='/api/status':
            # 软件列表透传：客户端只在列表变化时带 apps，没带时保留上一份；带了（含空=关共享）就替换
            if 'apps' in d:
                apps=d.get('apps') if isinstance(d.get('apps'),list) else []
                clean=[]
                for a in apps[:500]:
                    if isinstance(a,dict) and a.get('pkg'):
                        clean.append({'name':str(a.get('name') or a['pkg'])[:80],'pkg':str(a['pkg'])[:120]})
                d['apps']=clean
            else:
                try:
                    old=json.loads(u['status'] or '{}')
                    if isinstance(old.get('apps'),list): d['apps']=old['apps']
                except Exception: pass
            c.execute('UPDATE users SET status=?,updated=? WHERE token=?',(json.dumps(d),int(time.time()),u['token'])); c.commit(); return self.send_j({'ok':1})
        if p=='/api/msg':
            c.execute('INSERT INTO msgs(pair_id,sender,kind,body,ts) VALUES(?,?,?,?,?)',(pid,u['name'],d.get('kind','chat'),d.get('body',''),int(time.time()))); c.commit(); return self.send_j({'ok':1})
        if p=='/api/control':
            act=d.get('action','')
            if act not in ('lock_screen','lock_app','unlock_app'): return self.send_j({'error':'bad action'},400)
            c.execute('INSERT OR REPLACE INTO control VALUES(?,?,?,?,?,?,?)',(pid,u['token'],act,str(d.get('pkg','')),'pending',int(time.time()),str(d.get('pinHash',''))[:200])); c.commit(); return self.send_j({'ok':1})
        if p=='/api/control/ack':
            c.execute("UPDATE control SET state='done',pin_hash='' WHERE pair_id=? AND requester!=?",(pid,u['token'])); c.commit(); return self.send_j({'ok':1})
        if p=='/api/remote':
            # 远程控制：只有正在看屏的一方（screen.requester 且 state=approved）能发，
            # 对方停投屏后指令立即失效；坐标 0~1 归一化，服务端只透传不存历史（取走即删旧的）。
            scr=c.execute('SELECT requester,state FROM screen WHERE pair_id=?',(pid,)).fetchone()
            if not scr or scr['requester']!=u['token'] or scr['state']!='approved':
                return self.send_j({'error':'对方还没同意投屏，不能控制'},403)
            act=d.get('action','')
            if act not in ('tap','swipe','back','home','recents'): return self.send_j({'error':'bad action'},400)
            def cl(v):
                try: return max(0.0,min(1.0,float(v)))
                except Exception: return 0.0
            dur=max(50,min(1500,int(d.get('dur',300) or 300)))
            c.execute('INSERT INTO remote(pair_id,requester,action,x,y,x2,y2,dur,ts) VALUES(?,?,?,?,?,?,?,?,?)',
                (pid,u['token'],act,cl(d.get('x')),cl(d.get('y')),cl(d.get('x2')),cl(d.get('y2')),dur,int(time.time())))
            c.execute('DELETE FROM remote WHERE pair_id=? AND ts<?',(pid,int(time.time())-60))
            c.commit(); return self.send_j({'ok':1})
        if p=='/api/screen/request':
            c.execute('INSERT OR REPLACE INTO screen VALUES(?,?,?,?,?)',(pid,u['token'],'requested','',int(time.time()))); c.commit(); return self.send_j({'ok':1})
        if p=='/api/screen/approve':
            c.execute("UPDATE screen SET state='approved',ts=? WHERE pair_id=?",(int(time.time()),pid)); c.commit(); return self.send_j({'ok':1})
        if p=='/api/screen/stop':
            c.execute("UPDATE screen SET state='stopped',frame='',ts=? WHERE pair_id=?",(int(time.time()),pid))
            c.execute('DELETE FROM remote WHERE pair_id=?',(pid,)); c.commit(); return self.send_j({'ok':1})
        if p=='/api/screen/frame':
            c.execute("UPDATE screen SET frame=?,ts=? WHERE pair_id=? AND state='approved'",(d.get('frame',''),int(time.time()),pid)); c.commit(); return self.send_j({'ok':1})
        return self.send_j({'error':'not found'},404)
    def do_GET(self):
        c=db()
        if self.path=='/health': return self.send_j({'ok':1})
        u=self.user(c)
        if not u: return self.send_j({'error':'未配对'},401)
        pid=u['pair_id']
        path=self.path.split('?')[0]
        if path=='/api/remote':
            # 被控制方拉取：仅投屏进行中有效，since 为上次已执行的指令 id
            scr=c.execute('SELECT requester,state FROM screen WHERE pair_id=?',(pid,)).fetchone()
            if not scr or scr['requester']==u['token'] or scr['state']!='approved':
                return self.send_j({'cmds':[],'active':0})
            since=0
            if 'since=' in self.path:
                try: since=int(self.path.split('since=')[1].split('&')[0])
                except Exception: since=0
            rows=c.execute('SELECT id,action,x,y,x2,y2,dur FROM remote WHERE pair_id=? AND requester!=? AND id>? ORDER BY id LIMIT 50',
                (pid,u['token'],since)).fetchall()
            return self.send_j({'cmds':[dict(r) for r in rows],'active':1})
        if path=='/api/screen/frame':
            scr=c.execute('SELECT requester,state,frame,ts FROM screen WHERE pair_id=?',(pid,)).fetchone()
            if not scr: return self.send_j({'state':'none','frame':''})
            return self.send_j({'mine':scr['requester']==u['token'],'state':scr['state'],
                'frame':scr['frame'] if scr['requester']==u['token'] else '','ts':scr['ts']})
        partner=c.execute('SELECT name,status,updated FROM users WHERE pair_id=? AND token!=?',(pid,u['token'])).fetchone()
        msgs=c.execute('SELECT sender,kind,body,ts FROM msgs WHERE pair_id=? ORDER BY id DESC LIMIT 100',(pid,)).fetchall()
        scr=c.execute('SELECT requester,state,frame,ts FROM screen WHERE pair_id=?',(pid,)).fetchone()
        ctl=c.execute('SELECT requester,action,pkg,state,ts,pin_hash FROM control WHERE pair_id=?',(pid,)).fetchone()
        return self.send_j({
          'partner':({'name':partner['name'],'status':json.loads(partner['status'] or '{}'),'updated':partner['updated']} if partner else None),
          'msgs':[dict(m) for m in reversed(msgs)],
          'screen':({'mine':scr['requester']==u['token'],'state':scr['state'],'frame':scr['frame'] if scr['requester']==u['token'] else '','ts':scr['ts']} if scr else None),
          'control':({'mine':ctl['requester']==u['token'],'action':ctl['action'],'pkg':ctl['pkg'],'state':ctl['state'],'ts':ctl['ts'],'pinHash':(ctl['pin_hash'] or '') if ctl['requester']!=u['token'] else ''} if ctl else None)})
if __name__=='__main__':
    port=int(os.environ.get('PORT','8765')); print('listening',port); ThreadingHTTPServer(('0.0.0.0',port),H).serve_forever()
