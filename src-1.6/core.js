(function boot(n){
'use strict';
var T='%T%',P=window.__parus; if(window['__p'+T])return;
if(!P||!P.cfg){if((n|0)<60)setTimeout(function(){boot((n|0)+1)},n<10?10:100);return}
var disp={}; try{Object.defineProperty(window,'__p'+T,{value:function(a,b,c){if(disp.cmd)disp.cmd(a,b,c)}});}catch(e){}
var cfg; try{cfg=JSON.parse(P.cfg(T,location.href))||{};}catch(e){cfg={};}
if(cfg.plain)return;
var top_=window===window.top;
var log=function(){};
/* ---------- приватность ---------- */
try{
 if(cfg.gpc){Object.defineProperty(Navigator.prototype,'globalPrivacyControl',{get:function(){return true},configurable:true});Object.defineProperty(Navigator.prototype,'doNotTrack',{get:function(){return '1'},configurable:true});}
 if(cfg.nortc){['RTCPeerConnection','webkitRTCPeerConnection'].forEach(function(n){try{Object.defineProperty(window,n,{value:undefined,configurable:true})}catch(e){}});}
}catch(e){}
/* ---------- скриптлеты ---------- */
function rx(s){ if(!s)return /^/; if(s.length>1&&s[0]==='/'&&s.lastIndexOf('/')>0){var k=s.lastIndexOf('/');try{return new RegExp(s.slice(1,k),s.slice(k+1))}catch(e){}} return new RegExp(s.replace(/[.*+?^${}()|[\]\\]/g,'\\$&'));}
function neg(s){var n=false;if(s&&s[0]==='!'){n=true;s=s.slice(1)}var r=rx(s);return function(x){r.lastIndex=0;return r.test(x)!==n}}
function val(v){switch(v){case undefined:case'undefined':return undefined;case'false':return false;case'true':return true;case'null':return null;case"''":case'':return '';case'[]':case'emptyArr':return[];case'{}':case'emptyObj':return{};case'noopFunc':return function(){};case'trueFunc':return function(){return true};case'falseFunc':return function(){return false};case'throwFunc':return function(){throw ''};case'noopPromiseResolve':return function(){return Promise.resolve(new Response())};case'noopPromiseReject':return function(){return Promise.reject()};}
 if(/^-?\d+(\.\d+)?$/.test(v))return parseFloat(v);return v;}
function chain(path,make){ // make(owner,prop) вызывается на последнем звене
 (function go(o,p){var i=p.indexOf('.');if(i<0){make(o,p);return}
  var k=p.slice(0,i),rest=p.slice(i+1),v=o[k];
  if(v instanceof Object||(typeof v==='object'&&v!==null)){go(v,rest);return}
  if(v!==undefined&&v!==null)return;
  var d=Object.getOwnPropertyDescriptor(o,k);if(d&&!d.configurable)return;
  Object.defineProperty(o,k,{configurable:true,get:function(){return v},set:function(n){v=n;if(n instanceof Object)go(n,rest)}});
 })(window,path);}
var MAGIC='p'+T;
window.addEventListener('error',function(e){if(e.message&&e.message.indexOf(MAGIC)>=0){e.preventDefault();e.stopImmediatePropagation()}},true);
function boom(){throw new ReferenceError(MAGIC)}
function setC(path,v){v=val(v);chain(path,function(o,p){var d=Object.getOwnPropertyDescriptor(o,p);if(d&&d.configurable===false){try{o[p]=v}catch(e){}return}Object.defineProperty(o,p,{configurable:true,get:function(){return v},set:function(){}})})}
function prune(o,paths,need){
 function has(x,p){var s=p.split('.');for(var i=0;i<s.length;i++){if(x===null||typeof x!=='object')return false;if(s[i]==='[]'||s[i]==='*'||s[i]==='[-]'){var r=s.slice(i+1).join('.');return Object.keys(x).some(function(k){return !r||has(x[k],r)})}if(!(s[i]in x))return false;x=x[s[i]]}return true}
 function del(x,s){if(x===null||typeof x!=='object')return;var k=s[0];
  if(s.length===1){if(k==='*'||k==='[]')Object.keys(x).forEach(function(q){delete x[q]});else if(k in x)delete x[k];return}
  if(k==='[]'||k==='*'){Object.keys(x).forEach(function(q){del(x[q],s.slice(1))});return}
  if(k==='[-]'&&Array.isArray(x)){for(var i=x.length-1;i>=0;i--)if(has(x[i],s.slice(1).join('.')))x.splice(i,1);return}
  if(k in x)del(x[k],s.slice(1))}
 if(o===null||typeof o!=='object')return o;
 if(need.length&&!need.every(function(n){return has(o,n)}))return o;
 paths.forEach(function(p){del(o,p.split('.'))});return o}
var jp=[],xhrIf=[],fetchIf=[],evt=[],st=[],si=[],pruneResp=[];
function words(s){return (s||'').split(/\s+/).filter(Boolean)}
function reqTest(spec){if(!spec)return function(){return false};var ps=words(spec).map(function(w){var i=w.indexOf(':');if(i>0&&/^(url|method|mode|body|credentials|type)$/.test(w.slice(0,i)))return[w.slice(0,i),neg(w.slice(i+1))];return['url',neg(w)]});
 return function(q){return ps.every(function(p){return p[1](String(q[p[0]]===undefined?'':q[p[0]]))})}}
var S={
 aopr:function(p){chain(p,function(o,k){var d=Object.getOwnPropertyDescriptor(o,k);if(d&&d.configurable===false)return;Object.defineProperty(o,k,{configurable:true,get:boom,set:function(){}})})},
 aopw:function(p){chain(p,function(o,k){try{delete o[k]}catch(e){}var d=Object.getOwnPropertyDescriptor(o,k);if(d&&d.configurable===false)return;Object.defineProperty(o,k,{configurable:true,get:function(){return undefined},set:boom})})},
 acs:function(p,needle){var re=rx(needle),me=document.currentScript;chain(p,function(o,k){var v=o[k],d=Object.getOwnPropertyDescriptor(o,k);if(d&&d.configurable===false)return;
   var g=d&&d.get,s=d&&d.set;function t(){var c=document.currentScript;if(c&&c!==me&&!c.src&&re.test(c.textContent))boom()}
   Object.defineProperty(o,k,{configurable:true,get:function(){t();return g?g.call(this):v},set:function(n){t();if(s)s.call(this,n);else v=n}})})},
 aost:function(p,needle){var re=rx(needle);chain(p,function(o,k){var v=o[k],d=Object.getOwnPropertyDescriptor(o,k);if(d&&d.configurable===false)return;function t(){if(needle&&re.test(new Error().stack||''))boom()}Object.defineProperty(o,k,{configurable:true,get:function(){t();return v},set:function(n){t();v=n}})})},
 set:setC,
 aeld:function(t,f){evt.push([neg(t),neg(f)])},
 nostif:function(f,d){st.push([f,d,0])}, nosiif:function(f,d){si.push([f,d,0])},
 'nano-stb':function(f,d,k){st.push([f,d||'1000',parseFloat(k)||.05])}, 'nano-sib':function(f,d,k){si.push([f,d||'1000',parseFloat(k)||.05])},
 nowoif:function(p){var n=p?neg(p==='0'||p==='1'?'':p):null,o=window.open;window.open=function(u){if(n&&!n(String(u)))return o.apply(this,arguments);return fakeWin()}},
 noeval:function(){window.eval=new Proxy(window.eval,{apply:function(){}})},
 'noeval-if':function(n){var r=neg(n);window.eval=new Proxy(window.eval,{apply:function(t,s,a){if(r(String(a[0])))return;return Reflect.apply(t,s,a)}})},
 'json-prune':function(a,b){jp.push([words(a),words(b)])},
 'json-prune-fetch-response':function(a,b){pruneResp.push([words(a),words(b)])},
 'json-prune-xhr-response':function(a,b){pruneResp.push([words(a),words(b)])},
 'no-xhr-if':function(s){xhrIf.push(reqTest(s))}, 'no-fetch-if':function(s){fetchIf.push(reqTest(s))},
 nowebrtc:function(){try{window.RTCPeerConnection=window.webkitRTCPeerConnection=undefined}catch(e){}},
 lsi:function(k,v){store(window.localStorage,k,v)}, ssi:function(k,v){store(window.sessionStorage,k,v)},
 'remove-cookie':function(n){var r=rx(n);function f(){document.cookie.split(';').forEach(function(c){var k=c.split('=')[0].trim();if(!r.test(k))return;var e=k+'=;expires=Thu, 01 Jan 1970 00:00:00 GMT';var h=location.hostname.split('.');document.cookie=e;document.cookie=e+';path=/';for(var i=0;i<h.length-1;i++)document.cookie=e+';path=/;domain=.'+h.slice(i).join('.')})}f();window.addEventListener('load',f)},
 'set-cookie':function(n,v,p){if(document.cookie.indexOf(n+'=')<0)document.cookie=encodeURIComponent(n)+'='+encodeURIComponent(v||'')+';path='+(p||'/')+';max-age=31536000'},
 ra:function(a,s){var A=a.split(/\s*\|\s*/);each(s||A.map(function(x){return'['+x+']'}).join(','),function(e){A.forEach(function(x){e.removeAttribute(x)})})},
 rc:function(a,s){var A=a.split(/\s*\|\s*/);each(s||A.map(function(x){return'.'+x}).join(','),function(e){A.forEach(function(x){e.classList.remove(x)})})},
 rmnt:function(n,t){var r=rx(t),N=n.toUpperCase();nodes(function(e){if((N==='SCRIPT'||N==='STYLE'||N==='#TEXT')&&e.nodeName.toUpperCase()===N&&r.test(e.textContent)&&e!==document.currentScript)e.textContent=''})},
 'href-sanitizer':function(s,a){each(s,function(e){var v='';if(!a||a==='text')v=(e.textContent||'').trim();else if(a[0]==='[')v=e.getAttribute(a.slice(1,-1));else if(a[0]==='?')try{v=new URL(e.href).searchParams.get(a.slice(1))}catch(x){}if(/^https?:\/\//.test(v||''))e.href=v})},
 'popads-dummy':function(){try{delete window.PopAds;delete window.popns;Object.defineProperties(window,{PopAds:{value:{}},popns:{value:{}}})}catch(e){}},
 nobab:function(){try{window.BlockAdBlock=function(){};setC('blockAdBlock.check','noopFunc')}catch(e){}},
 nofab:function(){var F=function(){};var o=F.prototype;['check','clearEvent','emitEvent','on','setOption','options'].forEach(function(k){o[k]=function(){return this}});o.onNotDetected=function(f){try{f()}catch(e){}return this};o.onDetected=function(){return this};var i=new F();['FuckAdBlock','BlockAdBlock','SniffAdBlock'].forEach(function(k){try{Object.defineProperty(window,k,{value:F})}catch(e){}});['fuckAdBlock','blockAdBlock','sniffAdBlock'].forEach(function(k){try{Object.defineProperty(window,k,{value:i})}catch(e){}})},
 click:function(s){var d=0;each(s.split(',')[0],function(e){if(d<1){d++;e.click()}})}
};
var AL={'abort-on-property-read':'aopr','abort-on-property-write':'aopw','abort-current-script':'acs','abort-current-inline-script':'acs','abort-on-stack-trace':'aost','set-constant':'set','trusted-set':'set','trusted-set-constant':'set','addEventListener-defuser':'aeld','prevent-addEventListener':'aeld','no-setTimeout-if':'nostif','prevent-setTimeout':'nostif','setTimeout-defuser':'nostif','no-setInterval-if':'nosiif','prevent-setInterval':'nosiif','setInterval-defuser':'nosiif','no-window-open-if':'nowoif','window.open-defuser':'nowoif','prevent-window-open':'nowoif','adjust-setTimeout':'nano-stb','nano-setTimeout-booster':'nano-stb','adjust-setInterval':'nano-sib','nano-setInterval-booster':'nano-sib','prevent-fetch':'no-fetch-if','prevent-xhr':'no-xhr-if','set-local-storage-item':'lsi','trusted-set-local-storage-item':'lsi','set-session-storage-item':'ssi','cookie-remover':'remove-cookie','trusted-set-cookie':'set-cookie','remove-attr':'ra','remove-class':'rc','remove-node-text':'rmnt','prevent-eval-if':'noeval-if','trusted-click-element':'click'};
function store(s,k,v){try{if(v==='$remove$'){s.removeItem(k);return}if(v==='emptyArr')v='[]';if(v==='emptyObj')v='{}';s.setItem(k,v===undefined||v==="''"?'':v)}catch(e){}}
function fakeWin(){var f=function(){return p},p=new Proxy(f,{get:function(t,k){if(k==='closed')return false;if(k===Symbol.toPrimitive)return function(){return ''};if(k==='then')return undefined;return p},set:function(){return true},apply:function(){return p}});return p}
var obs=[],started=false;
/* d - только изменившиеся узлы; null - вся страница */
function tick(d){for(var i=0;i<obs.length;i++)try{obs[i](d)}catch(e){}}
function inside(d,s,f){if(!d){document.querySelectorAll(s).forEach(f);return}d.forEach(function(q){var n=q[0];if(!n.isConnected)return;if(n.matches(s))f(n);if(q[1]&&n.firstElementChild)n.querySelectorAll(s).forEach(f)})}
function watch(f){obs.push(f);if(document.documentElement)try{f(null)}catch(e){}if(started)return;started=true;
 observe();
 document.addEventListener('DOMContentLoaded',function(){tick(null)})}
function observe(){var q=false,all=true,dirty=new Map(),cost=0,run=function(){var d=all?null:Array.from(dirty);q=all=false;dirty.clear();var t=performance.now();tick(d);cost=performance.now()-t},
 go=function(m){if(m&&!all)for(var i=0;i<m.length;i++){var r=m[i];if(r.type==='attributes'){if(!dirty.has(r.target))dirty.set(r.target,0)}else for(var k=0;k<r.addedNodes.length;k++)if(r.addedNodes[k].nodeType===1)dirty.set(r.addedNodes[k],1);if(dirty.size>1500){all=true;dirty.clear();break}}
  /* не больше 8% времени страницы */if(q)return;q=true;setTimeout(run,Math.min(1500,Math.max(120,cost*12)))};(function on(){if(!document.documentElement){setTimeout(on,5);return}new MutationObserver(go).observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['class','id','src']});go()})()}
function each(s,f){watch(function(){document.querySelectorAll(s).forEach(f)})}
function nodes(f){var arm=function(){if(!document.documentElement){setTimeout(arm,1);return}new MutationObserver(function(m){m.forEach(function(x){x.addedNodes.forEach(function(n){try{f(n)}catch(e){}})})}).observe(document,{childList:true,subtree:true})};arm()}
function splitArgs(s){var a=[],c='';for(var i=0;i<s.length;i++){if(s[i]==='\\'&&s[i+1]===','){c+=',';i++}else if(s[i]===','){a.push(c.trim());c=''}else c+=s[i]}a.push(c.trim());return a.map(function(x){return x.length>1&&/^(['"]).*\1$/.test(x)&&x!=="''"?x.slice(1,-1):x})}
(cfg.js||[]).forEach(function(l){try{var a=splitArgs(l),n=a.shift().replace(/\.js$/,'');n=AL[n]||n;if(S[n])S[n].apply(null,a)}catch(e){}});
/* YouTube: убрать рекламу из ответа плеера */
var yt=cfg.yt&&/(^|\.)youtube(-nocookie)?\.com$/.test(location.hostname);
if(yt){jp.push([['adPlacements','adSlots','playerAds','adBreakHeartbeatParams','playerResponse.adPlacements','playerResponse.adSlots','playerResponse.playerAds'],[]]);pruneResp.push(jp[jp.length-1]);
 (function(){var v;try{Object.defineProperty(window,'ytInitialPlayerResponse',{configurable:true,get:function(){return v},set:function(n){v=prune(n,jp[jp.length-1][0],[])}})}catch(e){}})();
 watch(function(){var b=document.querySelector('.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytp-skip-ad-button');if(b)b.click();var a=document.querySelector('.ad-showing video');if(a&&a.duration>0&&isFinite(a.duration))a.currentTime=a.duration})}
if(jp.length){var jparse=JSON.parse;JSON.parse=new Proxy(jparse,{apply:function(t,s,a){var r=Reflect.apply(t,s,a);jp.forEach(function(j){prune(r,j[0],j[1])});return r}});
 var rj=Response.prototype.json;Response.prototype.json=new Proxy(rj,{apply:function(t,s,a){return Reflect.apply(t,s,a).then(function(r){jp.concat(pruneResp).forEach(function(j){prune(r,j[0],j[1])});return r})}})}
function timer(name,list){if(!list.length)return;var o=window[name];window[name]=new Proxy(o,{apply:function(t,s,a){var src=String(a[0]),d=a[1];
 for(var i=0;i<list.length;i++){var L=list[i];if(L[2]){if((L[0]===undefined||L[0]===''||L[0]==='*'||rx(L[0]).test(src))&&(L[1]==='*'||+L[1]===+d))a[1]=d*L[2]}
  else{var fm=L[0]?neg(L[0])(src):null,dm=null;if(L[1]!==undefined&&L[1]!==''){var nd=L[1][0]==='!',dv=parseInt(nd?L[1].slice(1):L[1]);dm=(dv===+d)!==nd}if((fm!==null||dm!==null)&&fm!==false&&dm!==false)a[0]=function(){}}}
 return Reflect.apply(t,s,a)}})}
timer('setTimeout',st);timer('setInterval',si);
if(evt.length){var ael=EventTarget.prototype.addEventListener;EventTarget.prototype.addEventListener=new Proxy(ael,{apply:function(t,s,a){try{var ty=String(a[0]),h=String(a[1]&&a[1].handleEvent||a[1]);if(evt.some(function(e){return e[0](ty)&&e[1](h)}))return}catch(e){}return Reflect.apply(t,s,a)}})}
/* ---------- скрытие рекламных блоков ---------- */
function css(t){if(!t)return;try{var s=new CSSStyleSheet();t.split('\n').forEach(function(r){if(r)try{s.insertRule(r,s.cssRules.length)}catch(e){}});document.adoptedStyleSheets=[].concat(Array.prototype.slice.call(document.adoptedStyleSheets),[s])}
 catch(e){var ap=function(){var h=document.head||document.documentElement;if(!h){setTimeout(ap,5);return}var el=document.createElement('style');el.textContent=t;h.appendChild(el)};ap()}}
if(cfg.css)css(cfg.css);
if(cfg.user)css(cfg.user);
if(cfg.gen){var seen={};watch(function(d){var n=[];inside(d,'[class],[id]',function(e){var z=e.getAttribute('class')+'|'+e.id;if(e.__pz===z)return;e.__pz=z;if(e.id&&typeof e.id==='string'){var i='#'+e.id;if(!seen[i]){seen[i]=1;n.push(i)}}if(e.classList)e.classList.forEach(function(c){c='.'+c;if(!seen[c]){seen[c]=1;n.push(c)}})});if(n.length)css(P.gen(T,location.href,JSON.stringify(n)))})}
/* процедурные селекторы */
function parseProc(s){var ops=[],re=/:(has-text|contains|-abp-contains|upward|style|remove|xpath|remove-attr|remove-class|matches-path)\(/g,m,pos=0;
 while((m=re.exec(s))){var d=1,i=re.lastIndex;for(;i<s.length&&d;i++){if(s[i]==='\\'){i++;continue}if(s[i]==='(')d++;else if(s[i]===')')d--}
  if(m.index>pos)ops.push(['css',s.slice(pos,m.index)]);ops.push([m[1],s.slice(re.lastIndex,i-1)]);pos=re.lastIndex=i}
 if(pos<s.length)ops.push(['css',s.slice(pos)]);return ops}
function runProc(ops){var cur=[document],act=null;
 for(var i=0;i<ops.length;i++){var o=ops[i][0],a=ops[i][1],nx=[];
  if(o==='css'){cur.forEach(function(e){if(e===document)nx.push.apply(nx,document.querySelectorAll(a));else if(/^\s*[>+~\s]/.test(a)){if(e.parentElement)nx.push.apply(nx,e.querySelectorAll(':scope '+a.replace(/^\s+/,'')))}else if(e.matches(a))nx.push(e)});cur=nx}
  else if(o==='has-text'||o==='contains'||o==='-abp-contains'){var r=rx(a);cur=cur.filter(function(e){return e!==document&&r.test(e.textContent)})}
  else if(o==='upward'){cur.forEach(function(e){if(/^\d+$/.test(a)){for(var k=+a;k>0&&e;k--)e=e.parentElement}else e=e.parentElement&&e.parentElement.closest(a);if(e&&nx.indexOf(e)<0&&e!==document.body&&e!==document.documentElement)nx.push(e)});cur=nx}
  else if(o==='xpath'){cur.forEach(function(e){var x=document.evaluate(a,e,null,7,null);for(var k=0;k<x.snapshotLength;k++)if(x.snapshotItem(k).nodeType===1)nx.push(x.snapshotItem(k))});cur=nx}
  else if(o==='matches-path'){if(!neg(a)(location.pathname+location.search))return;}
  else act=[o,a]}
 cur.forEach(function(e){if(e===document||!e.style)return;if(!act){if(e.style.getPropertyValue('display')!=='none')e.style.setProperty('display','none','important')}else if(act[0]==='remove')e.remove();else if(act[0]==='style'){if(e.__ps!==act[1]){e.__ps=act[1];e.style.cssText+=';'+act[1]}}else if(act[0]==='remove-attr')e.removeAttribute(act[1]);else if(act[0]==='remove-class')e.classList.remove(act[1])})}
if(cfg.proc&&cfg.proc.length){var simple='',ps=[];cfg.proc.forEach(function(s){var o=parseProc(s);if(o.length===2&&o[0][0]==='css'&&o[1][0]==='style')simple+=o[0][1]+'{'+o[1][1]+'}\n';else ps.push(o)});css(simple);if(ps.length)watch(function(){ps.forEach(function(o){try{runProc(o)}catch(e){}})})}
/* ---------- видео ---------- */
var HERE=/^http/.test(location.href)?location.href:(document.referrer||document.baseURI||'');
var sent={},FK='k'+T.slice(0,6)+T.slice(-5)+'v',vids={},vn=0,fid=Math.random().toString(36).slice(2,8);
function media(u,kind,el,o){try{o=o||{};if(!u||/^(blob|data|mediasource|about):/.test(u)){if(kind!=='play')return'';u=''}
 else{u=new URL(u,location.href).href;if(!/^https?:/.test(u))return'';var key=kind+u;if(sent[key]&&kind!=='play'&&kind!=='net')return'';sent[key]=1}
 return P.media(T,JSON.stringify({u:u,k:kind,p:HERE,r:document.referrer,t:document.title,d:el&&isFinite(el.duration)?el.duration:0,c:el?el.currentTime||0:0,h:el?el.videoHeight||0:0,a:!!(el&&el.tagName==='AUDIO'),i:el&&el.poster||'',id:o.id||'',f:o.f||0,m:o.m||0,mu:!!(el&&el.muted),w:el?el.offsetWidth:0,l:!!(el&&el.loop),s:el?String(el.currentSrc||el.src||'').slice(0,300):''}))||''}catch(e){return''}}
var VR=/\.(m3u8|mpd|mp4|m4v|webm|mkv|mov|flv|avi|3gp|ogv)(\?|#|$)/i;
function sniff(u,t){if(typeof t!=='string')return;var a=t.slice(0,400).replace(/^\uFEFF?\s*/,'');if(a.slice(0,7)==='#EXTM3U')media(u,'net',null,{m:/#EXT-X-STREAM-INF/.test(t)?1:2});else if(/^(<\?xml[^>]*>\s*)?(<!--[\s\S]*?-->\s*)?<MPD[\s>]/.test(a))media(u,'net',null,{m:3})}
function text(u,t){if(typeof t==='string'&&t.replace(/^\s*/,'').slice(0,7)==='#EXTM3U'){try{P.list(T,t,HERE,/#EXT-X-STREAM-INF/.test(t)?1:2)}catch(e){}}}
function rect(v){var r=v.getBoundingClientRect();return[r.left,r.top,r.width,r.height]}
/* сайт поставил в тот же элемент другой ролик */
function moved(o){return o.mode==='take'&&o.src&&src(o.v)!==o.src}
function report(){for(var id in vids){var o=vids[id],v=o.v;if(!o.mode)continue;if(!v.isConnected||moved(o)&&v.paused){mode(o,'');up({t:'g',id:id});continue}
  var r=rect(v),f=document.fullscreenElement;var st={t:'r',id:id,r:r};if(o.mode==='skin')st.s={p:Math.round(v.currentTime*1000),d:isFinite(v.duration)?Math.round(v.duration*1000):-1,b:v.buffered.length?Math.round(v.buffered.end(v.buffered.length-1)*1000):0,s:v.paused,w:v.readyState<3&&!v.paused,e:v.ended,vw:v.videoWidth,vh:v.videoHeight};up(st)}}
function up(m){if(top_){if(m.t==='x'){document.documentElement.style.overflow=m.x?'hidden':'';return}if(m.t==='g')P.gone(T,m.id);else P.rect(T,m.id,m.r[0]+window.scrollX,m.r[1]+window.scrollY,m.r[2],m.r[3],m.s?JSON.stringify(m.s):'')}else{var q={};q[FK]=m;try{window.parent.postMessage(q,'*')}catch(e){}}}
var onMsg=function(e){var d=e.data;if(!d||typeof d!=='object'||!d[FK])return;e.stopImmediatePropagation();var m=d[FK];
 if(m.t==='c'){if(e.source===window.parent)disp.cmd(m.id,m.c,m.v);return}
 if(m.t==='x'){for(var z=document.querySelectorAll('iframe,frame'),y=0;y<z.length;y++)if(z[y].contentWindow===e.source)sty(z[y],m.x,true);up(m);return}
 if(m.r){var fs=document.querySelectorAll('iframe,frame'),f=null;for(var i=0;i<fs.length;i++)if(fs[i].contentWindow===e.source)f=fs[i];if(!f)return;var r=f.getBoundingClientRect(),k=f.offsetWidth?r.width/f.offsetWidth:1;m.r=[r.left+f.clientLeft*k+m.r[0]*k,r.top+f.clientTop*k+m.r[1]*k,Math.min(m.r[2]*k,r.width),Math.min(m.r[3]*k,r.height)]}up(m)};
function sty(v,on,full){var p=['position','z-index','top','left','right','bottom','width','height','max-width','max-height','background','object-fit','transform'];if(on&&!v.__os)v.__os=v.getAttribute('style')||' ';if(!on){if(v.__os){v.setAttribute('style',v.__os===' '?'':v.__os);v.__os=null}return}
 var S=function(k,x){v.style.setProperty(k,x,'important')};if(full){S('position','fixed');S('top','0');S('left','0');S('width','100%');S('height','100%');S('max-width','none');S('max-height','none');S('z-index','2147483647');S('background','#000');S('transform','none')}else{if(getComputedStyle(v).position==='static')S('position','relative');S('z-index','2147483000');S('background','#000')}}
var rep=null;function mode(o,m){o.mode=m;o.src=m?src(o.v):'';if(m&&!rep)rep=setInterval(report,m==='skin'?250:250);sty(o.v,false);if(m==='skin')sty(o.v,true,!!document.fullscreenElement);var any=false;for(var i in vids)if(vids[i].mode)any=true;if(!any&&rep){clearInterval(rep);rep=null}if(m)report()}
function kids(c,x){document.querySelectorAll('iframe,frame').forEach(function(f){var q={};q[FK]={t:'c',id:'*',c:c,v:x};try{f.contentWindow.postMessage(q,'*')}catch(e){}})}
disp.cmd=function(id,c,x){if(id==='*'){kids(c,x);if(c==='adopt'){var b=null,bs=0;document.querySelectorAll('video').forEach(function(v){var a=v.offsetWidth*v.offsetHeight*(v.paused?.2:1);if(a>bs&&v.readyState>0){bs=a;b=v}});if(b){hook(b);offer(b,true)}}return}
 var o=vids[id];if(!o){document.querySelectorAll('iframe,frame').forEach(function(f){var q={};q[FK]={t:'c',id:id,c:c,v:x};try{f.contentWindow.postMessage(q,'*')}catch(e){}});return}var v=o.v;
 if(c==='play'){o.want=1;v.play()}else if(c==='pause')v.pause();else if(c==='seek')v.currentTime=x;else if(c==='rate')v.playbackRate=v.defaultPlaybackRate=x;else if(c==='loop')v.loop=!!x;
 else if(c==='fit'){if(o.mode==='skin')v.style.setProperty('object-fit',['contain','cover','fill','contain','contain'][x],'important')}
 else if(c==='boost'){try{if(!o.ga){var ac=new(window.AudioContext||window.webkitAudioContext)();o.ga=ac.createGain();ac.createMediaElementSource(v).connect(o.ga);o.ga.connect(ac.destination)}o.ga.gain.value=x}catch(e){}}
 else if(c==='take'){mode(o,'take');v.pause()}else if(c==='skin')mode(o,'skin');
 else if(c==='back'){/* вернуть плеер сайта */o.no=src(v);mode(o,'');if(x>=0&&isFinite(v.duration)&&v.duration>0)try{v.currentTime=x/1000}catch(e){}v.play()}
 else if(c==='retry'){/* свой движок не смог: играем видео страницы в своём интерфейсе */o.no='';o.web=src(v);mode(o,'');if(x>0)try{v.currentTime=x/1000}catch(e){}v.play()}
 else if(c==='stop'){mode(o,'');v.pause();if(x>0&&isFinite(v.duration))try{v.currentTime=x/1000}catch(e){}}
 else if(c==='ended'){mode(o,'');o.no=src(v);v.addEventListener('ended',function(){o.no=''},{once:true});try{if(isFinite(v.duration)&&v.duration>1)v.currentTime=v.duration-.3;v.play()}catch(e){}}
 else if(c==='max'){o.max=!!x;sty(v,false);if(o.mode==='skin')sty(v,true,!!x);up({t:'x',x:!!x})}
 else if(c==='fs'){var f=document.fullscreenElement;if(x){if(!f)(v.requestFullscreen||v.webkitRequestFullscreen).call(v)}else if(f)document.exitFullscreen()}};
function src(v){return String(v.currentSrc||v.src||'x')}
/* беззвучное превью: маленькое или внутри ссылки. Его не перехватываем, иначе оно выгонит главный ролик */
function teaser(v){if(!v.muted&&v.volume>0)return false;if(v.loop&&!v.controls)return true;if(v.closest&&v.closest('a[href]'))return true;return v.offsetWidth<innerWidth*.55&&v.offsetHeight<innerHeight*.7}
var onHide=function(){for(var i in vids)if(vids[i].mode){mode(vids[i],'');up({t:'g',id:i})}};
var onFs=function(){for(var i in vids)if(vids[i].mode==='skin'){sty(vids[i].v,false);sty(vids[i].v,true,vids[i].max||!!document.fullscreenElement)}};
function offer(v,force){if(v.tagName!=='VIDEO')return;if(!v.__pid){v.__pid=fid+(++vn);vids[v.__pid]={v:v,mode:''}}var o=vids[v.__pid];if(o.mode==='take'){if(!moved(o)){v.pause();return}mode(o,'')}if(o.mode==='skin'||(!force&&o.no===src(v)))return;o.no='';
 if(!force&&(v.offsetWidth<180||v.offsetHeight<90||teaser(v)))return;var r=media(v.currentSrc||v.src,'play',v,{id:v.__pid,f:force?1:0,m:o.web===src(v)?9:0});if(r==='take'){mode(o,'take');v.pause()}else if(r==='skin')mode(o,'skin')}
function scanV(d){document.querySelectorAll('video,audio').forEach(function(v){if(v.currentSrc)media(v.currentSrc,'el',v);else if(v.src)media(v.src,'el',v);v.querySelectorAll('source').forEach(function(s){if(s.src)media(s.src,'el',v)});hook(v)});
 inside(d,'a[href]',function(a){if(a.__pv)return;a.__pv=1;if(VR.test(a.pathname||''))media(a.href,'link')});
 if(top_&&!d)document.querySelectorAll('meta[property="og:video"],meta[property="og:video:url"],meta[property="og:video:secure_url"],meta[itemprop="contentUrl"]').forEach(function(m){if(VR.test(m.content||''))media(m.content,'el')})}
function hook(v){if(v.__pv)return;v.__pv=1;v.addEventListener('loadedmetadata',function(){media(v.currentSrc,'el',v)});v.addEventListener('playing',function(){media(v.currentSrc||v.src,'el',v);offer(v)});v.addEventListener('play',function(){var o=vids[v.__pid];if(o&&o.mode==='take'&&!moved(o))v.pause()});
 v.addEventListener('volumechange',function(){if(!v.muted&&!v.paused&&v.readyState>1&&!teaser(v)){var o=vids[v.__pid];if(!o||!o.mode)offer(v)}})}
/* фреймы без своего адреса: скрипт на старте в них не попадает, заходим из родителя */
function blanks(){document.querySelectorAll('iframe,frame').forEach(function(f){try{var w=f.contentWindow;if(!w||w['__p'+T]||!/^about:/.test(w.location.href))return;if(!w.__parus)w.__parus=P;w.eval('('+boot.toString()+')(0)')}catch(e){}})}
watch(blanks);setInterval(blanks,1500);
watch(scanV);var onPlay=function(e){if(e.target&&e.target.play)hook(e.target);scanV([])};
/* document.open() в странице снимает все обработчики: ставим их заново */
function arm(){window.addEventListener('message',onMsg,true);window.addEventListener('pagehide',onHide,true);document.addEventListener('fullscreenchange',onFs,true);document.addEventListener('play',onPlay,true);var r=document.documentElement;if(r&&!r.__pzr){r.__pzr=1;if(r!==seenRoot){seenRoot=r;observe()}}}
var seenRoot=document.documentElement;arm();setInterval(function(){var r=document.documentElement;if(r&&!r.__pzr){arm();tick(null)}},700);
/* видео в закрытых деревьях и созданные без вставки в страницу */
try{var op=HTMLMediaElement.prototype.play;HTMLMediaElement.prototype.play=new Proxy(op,{apply:function(t,s,a){try{hook(s)}catch(e){}return Reflect.apply(t,s,a)}})}catch(e){}
try{var oc=URL.createObjectURL;URL.createObjectURL=new Proxy(oc,{apply:function(t,s,a){var b=a[0];try{if(b instanceof Blob&&b.size<3e6&&!/^(image|video|audio|font)/.test(b.type)){b.slice(0,64).text().then(function(h){if(/^\s*#EXTM3U/.test(h))b.text().then(function(x){text('',x)})})}}catch(e){}return Reflect.apply(t,s,a)}})}catch(e){}
/* запрет автозапуска по правилам Chrome: без звука можно, со звуком - если человек уже нажимал на страницу. Сколько сайт потом готовил видео, неважно */
if(cfg.noauto){var gest=!!cfg.act;['touchend','click','keydown'].forEach(function(n){window.addEventListener(n,function(){gest=true},true)});var live=function(){try{if(navigator.userActivation&&navigator.userActivation.hasBeenActive)return true}catch(e){}return gest};
 document.addEventListener('play',function(e){var v=e.target;if(!v.pause||v.__ok)return;if(live()){v.__ok=1;return}if(v.muted||v.volume===0)return;v.pause()},true)}
/* сообщаем браузеру точный тип запроса: иначе фильтры путают видео и данные с рекламными маячками */
function said(u,ping){try{if(P.req&&/^https?:/.test(u)&&new URL(u).host!==location.host)P.req(T,u,!!ping)}catch(e){}}
if(navigator.sendBeacon)try{Navigator.prototype.sendBeacon=new Proxy(Navigator.prototype.sendBeacon,{apply:function(t,s,a){try{said(new URL(a[0],location.href).href,true)}catch(e){}return Reflect.apply(t,s,a)}})}catch(e){}
var xo=XMLHttpRequest.prototype.open,xs=XMLHttpRequest.prototype.send;
XMLHttpRequest.prototype.open=function(m,u){try{this.__pu=new URL(u,location.href).href;this.__pm=m}catch(e){}return xo.apply(this,arguments)};
XMLHttpRequest.prototype.send=function(b){var x=this,u=x.__pu||'';said(u);
 try{if(xhrIf.length&&xhrIf.some(function(f){return f({url:u,method:x.__pm||'GET',body:b})})){var d=function(k,v){Object.defineProperty(x,k,{value:v,configurable:true})};d('readyState',4);d('status',200);d('statusText','OK');d('response',x.responseType==='json'?{}:'');if(!x.responseType||x.responseType==='text')d('responseText','');setTimeout(function(){['readystatechange','load','loadend'].forEach(function(n){x.dispatchEvent(new Event(n))})},1);return}}catch(e){}
 x.addEventListener('load',function(){try{var L=x.responseURL||u,y=x.responseType;if(!y||y==='text')sniff(L,x.responseText);else if(y==='arraybuffer'&&x.response&&x.response.byteLength<3e6){var z=new Uint8Array(x.response,0,Math.min(300,x.response.byteLength)),q='';for(var i=0;i<z.length;i++)q+=String.fromCharCode(z[i]);if(/#EXTM3U|<MPD/.test(q))sniff(L,new TextDecoder().decode(x.response))}else if(y==='blob'&&x.response&&x.response.size<3e6)x.response.slice(0,300).text().then(function(h){if(/#EXTM3U|<MPD/.test(h))x.response.text().then(function(f){sniff(L,f)})});if(/mpegurl/i.test(x.getResponseHeader('content-type')||''))media(L,'net')}catch(e){}});return xs.apply(this,arguments)};
if(window.fetch){var of=window.fetch;window.fetch=new Proxy(of,{apply:function(t,s,a){var u='',m='GET';try{u=new URL(a[0]&&a[0].url||a[0],location.href).href;m=a[1]&&a[1].method||a[0]&&a[0].method||'GET'}catch(e){}
 try{if(fetchIf.length&&fetchIf.some(function(f){return f({url:u,method:m,body:a[1]&&a[1].body,mode:a[1]&&a[1].mode})}))return Promise.resolve(new Response('',{status:200,statusText:'OK'}))}catch(e){}
 said(u);var r=Reflect.apply(t,s,a);r.then(function(q){try{var c=q.headers.get('content-type')||'',n=+q.headers.get('content-length')||0,L=q.url||u;if(/mpegurl|dash\+xml/i.test(c)||VR.test(L)&&/\.(m3u8|mpd)(\?|$)/i.test(L))media(L,'net');if(q.ok&&n<3e6&&!q.bodyUsed&&(/mpegurl|xml/i.test(c)||(/^(text\/plain|application\/octet|binary)|^$/i.test(c)&&n>0)))q.clone().text().then(function(x){sniff(L,x)},function(){})}catch(e){}},function(){});return r}})}
/* ---------- голосовой ввод ---------- */
if(cfg.speech&&P.speech)(function(){var cur=null;function Ev(t,o){var e=new Event(t);for(var k in o||{})Object.defineProperty(e,k,{value:o[k]});return e}
 function SR(){var t=document.createDocumentFragment(),s=this;['addEventListener','removeEventListener','dispatchEvent'].forEach(function(k){Object.defineProperty(s,k,{value:t[k].bind(t)})});this.lang='';this.continuous=false;this.interimResults=false;this.maxAlternatives=1;this.grammars=null;['start','end','error','result','nomatch','audiostart','audioend','soundstart','soundend','speechstart','speechend'].forEach(function(k){s['on'+k]=null;t.addEventListener(k,function(e){var f=s['on'+k];if(typeof f==='function')f.call(s,e)})})}
 SR.prototype.start=function(){if(cur)throw new DOMException('recognition has already started','InvalidStateError');cur=this;P.speech(T,'start',this.lang||document.documentElement.lang||navigator.language||'',!!this.interimResults,location.hostname)};
 SR.prototype.stop=function(){if(cur===this)P.speech(T,'stop','',false,'')};SR.prototype.abort=function(){if(cur===this)P.speech(T,'abort','',false,'')};
 disp.sr=function(k,x,f){var s=cur;if(!s)return;if(k==='result'){var a={transcript:x,confidence:.9},r=[a];r.isFinal=!!f;r.item=function(i){return r[i]};var l=[r];l.item=function(i){return l[i]};s.dispatchEvent(Ev('result',{results:l,resultIndex:0,emma:null,interpretation:null}))}else if(k==='error')s.dispatchEvent(Ev('error',{error:x,message:''}));else{if(k==='end')cur=null;s.dispatchEvent(Ev(k))}};
 var cm=disp.cmd;disp.cmd=function(id,c,x){if(id!=='sr')return cm(id,c,x);if(cur)disp.sr(c,x&&x.t,x&&x.f);else document.querySelectorAll('iframe,frame').forEach(function(f){var q={};q[FK]={t:'c',id:id,c:c,v:x};try{f.contentWindow.postMessage(q,'*')}catch(e){}})};
 try{Object.defineProperty(window,'webkitSpeechRecognition',{value:SR,configurable:true,writable:true});Object.defineProperty(window,'SpeechRecognition',{value:SR,configurable:true,writable:true})}catch(e){}})();
/* ---------- масштаб и версия для ПК ---------- */
if(top_&&(cfg.desktop||cfg.zoom))watch(function(){var m=document.querySelector('meta[name=viewport]');if(cfg.desktop){if(!m&&document.head){m=document.createElement('meta');m.name='viewport';document.head.appendChild(m)}if(m&&m.content!=='width=1100')m.content='width=1100'}
 else if(m&&/user-scalable\s*=\s*(no|0)|maximum-scale\s*=\s*1/i.test(m.content))m.content=m.content.replace(/user-scalable\s*=\s*\w+/i,'user-scalable=yes').replace(/maximum-scale\s*=\s*[\d.]+/i,'maximum-scale=10')});
/* ---------- скрипт пользователя ---------- */
if(cfg.ujs&&top_){var run=function(){try{(0,eval)(cfg.ujs)}catch(e){}};if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',run);else run()}
})(0);
