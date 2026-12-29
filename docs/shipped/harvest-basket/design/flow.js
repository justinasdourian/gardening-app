const { chromium } = require('playwright'), http = require('http'), fs = require('fs'), O = '../out/project';
(async()=>{const srv=http.createServer((q,r)=>{try{r.setHeader('content-type',q.url.endsWith('js')?'text/javascript':'text/html');r.end(fs.readFileSync(O+q.url))}catch(e){r.statusCode=404;r.end()}}).listen(8124);const br=await chromium.launch();
await Promise.all(['Main','Fill','Hop','Season','Card'].map(async b=>{const p=await br.newPage({viewport:{width:390,height:990}});p.on('pageerror',e=>console.log(b,'ERR',e.message));await p.goto('http://localhost:8124/'+b+'.dc.html');await p.waitForTimeout(800);
const n=()=>p.evaluate(()=>[...document.querySelectorAll('svg use')].filter(u=>/^#cut/.test(u.getAttribute('href'))).length),txt=s=>p.getByText(s,{exact:true}).count(),o=[];
o.push('still '+await n());
if(b==='Card')await p.getByRole('button',{name:'Close',exact:true}).last().click();else await p.mouse.click(200,300);await p.waitForTimeout(200);o.push('skipped '+await n());
await p.getByRole('button',{name:/Sungold Tomato/}).click({position:{x:15,y:40}});await p.getByRole('button',{name:'Log harvest'}).click();await p.getByRole('button',{name:'Save'}).click();await p.waitForTimeout(400);o.push('logged later: '+await n()+' toast '+await txt('Harvest logged.'));
await p.waitForTimeout(3600);o.push('ended '+await n());
await p.getByRole('button',{name:/First/}).click();await p.waitForTimeout(1800);o.push('button first: '+await n());
const u=p.getByRole('button',{name:'Undo'});if(await u.count()){await u.click();await p.waitForTimeout(200);o.push('undo: fx '+await n()+' toast '+await txt('Harvest logged.'))}
console.log(b,o.join(' | '));await p.close()}));await br.close();srv.close()})()
