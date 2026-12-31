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
    CREATE TABLE IF NOT EXISTS games(pair_id TEXT, kind TEXT, state TEXT, ts INT, PRIMARY KEY(pair_id,kind));
    ''')
    cols=[r[1] for r in c.execute('PRAGMA table_info(control)')]
    if 'pin_hash' not in cols: c.execute("ALTER TABLE control ADD COLUMN pin_hash TEXT DEFAULT ''")
    c.commit(); c.close()
init()

def game_view(st,kind,u,partner):
    pn=partner['name'] if partner else ''
    if kind=='gomoku':
        return {'exists':1,'board':st['board'],'myColor':1 if u['token']==st.get('black') else 2,
          'turnMine':st.get('turn')==u['token'],'winner':('draw' if st.get('winner')=='draw' else 'me' if st.get('winner')==u['token'] else 'ta' if st.get('winner') else ''),
          'moves':st.get('moves',0),'partnerName':pn,'hasPartner':bool(partner and st.get('white'))}
    pt=partner['token'] if partner else ''
    return {'exists':1,'myRolled':u['token'] in st.get('rolls',{}),'taRolled':pt in st.get('rolls',{}),
      'lastMe':st.get('last',{}).get(u['token'],0),'lastTa':st.get('last',{}).get(pt,0),
      'scoreMe':st.get('scores',{}).get(u['token'],0),'scoreTa':st.get('scores',{}).get(pt,0),
      'round':st.get('round',1),'partnerName':pn,'hasPartner':bool(partner)}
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

        if p=='/api/game':
            kind=d.get('kind',''); act=d.get('action','')
            if kind not in ('gomoku','dice'): return self.send_j({'error':'bad kind'},400)
            partner=c.execute('SELECT token,name FROM users WHERE pair_id=? AND token!=?',(pid,u['token'])).fetchone()
            row=c.execute('SELECT state FROM games WHERE pair_id=? AND kind=?',(pid,kind)).fetchone()
            st=json.loads(row['state']) if row else None
            def save(st):
                c.execute('INSERT OR REPLACE INTO games VALUES(?,?,?,?)',(pid,kind,json.dumps(st),int(time.time()))); c.commit()
            if kind=='gomoku':
                N=11
                if act=='reset' or st is None:
                    st={'board':'0'*(N*N),'black':u['token'],'white':partner['token'] if partner else '','turn':u['token'],'winner':'','moves':0}
                    save(st); return self.send_j(game_view(st,kind,u,partner))
                if act!='move': return self.send_j({'error':'bad action'},400)
                if st.get('winner'): return self.send_j({'error':'这局结束了，点重开'},409)
                if st.get('turn')!=u['token']: return self.send_j({'error':'还没轮到你'},409)
                try: x=int(d.get('x')); y=int(d.get('y'))
                except Exception: return self.send_j({'error':'bad pos'},400)
                if not(0<=x<N and 0<=y<N): return self.send_j({'error':'bad pos'},400)
                b=list(st['board']); i=y*N+x
                if b[i]!='0': return self.send_j({'error':'这里有子了'},409)
                who='1' if u['token']==st['black'] else '2'; b[i]=who; st['moves']+=1
                def win():
                    for dx,dy in ((1,0),(0,1),(1,1),(1,-1)):
                        cnt=1
                        for sgn in (1,-1):
                            for k in range(1,5):
                                nx,ny=x+dx*k*sgn,y+dy*k*sgn
                                if 0<=nx<N and 0<=ny<N and b[ny*N+nx]==who: cnt+=1
                                else: break
                        if cnt>=5: return True
                    return False
                if win(): st['winner']=u['token']
                elif '0' not in b: st['winner']='draw'
                else: st['turn']=st['white'] if u['token']==st['black'] else st['black']
                st['board']=''.join(b); save(st); return self.send_j(game_view(st,kind,u,partner))
            else: # dice
                if act=='reset' or st is None:
                    st={'rolls':{},'scores':{},'last':{},'round':1}
                    save(st); return self.send_j(game_view(st,kind,u,partner))
                if act!='roll': return self.send_j({'error':'bad action'},400)
                if not partner: return self.send_j({'error':'对方还没配对'},409)
                if u['token'] in st['rolls']: return self.send_j({'error':'你掷过了，等对方'},409)
                st['rolls'][u['token']]=secrets.randbelow(6)+1
                if partner['token'] in st['rolls']:
                    me,ta=st['rolls'][u['token']],st['rolls'][partner['token']]
                    st['last']={u['token']:me,partner['token']:ta}
                    if me!=ta:
                        w=u['token'] if me>ta else partner['token']
                        st['scores'][w]=st['scores'].get(w,0)+1
                    st['rolls']={}; st['round']+=1
                save(st); return self.send_j(game_view(st,kind,u,partner))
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

        if path=='/api/game':
            kind=self.path.split('kind=')[1].split('&')[0] if 'kind=' in self.path else ''
            if kind not in ('gomoku','dice'): return self.send_j({'error':'bad kind'},400)
            partner=c.execute('SELECT token,name FROM users WHERE pair_id=? AND token!=?',(pid,u['token'])).fetchone()
            row=c.execute('SELECT state FROM games WHERE pair_id=? AND kind=?',(pid,kind)).fetchone()
            if not row: return self.send_j({'exists':0,'partnerName':partner['name'] if partner else ''})
            return self.send_j(game_view(json.loads(row['state']),kind,u,partner))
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
