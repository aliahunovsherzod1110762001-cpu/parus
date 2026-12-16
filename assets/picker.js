(function(){if(window.__pk){window.__pk();return}
var cur=null,box=document.createElement('div'),bar=document.createElement('div');
box.style.cssText='position:fixed;z-index:2147483646;pointer-events:none;background:rgba(220,50,50,.3);border:2px solid #d33;box-sizing:border-box';
bar.style.cssText='position:fixed;z-index:2147483647;left:8px;right:8px;bottom:12px;background:#222;color:#fff;font:15px sans-serif;border-radius:16px;padding:12px;text-align:center';
var bs='display:inline-block;margin:8px 4px 0;padding:10px 14px;border-radius:18px;background:#3b4a63;color:#fff';
bar.innerHTML='<div>Нажмите на блок, который нужно скрыть</div><span data-k="up" style="'+bs+'">Шире</span><span data-k="ok" style="'+bs+';background:#c33">Скрыть</span><span data-k="no" style="'+bs+'">Отмена</span>';
document.documentElement.appendChild(box);document.documentElement.appendChild(bar);
function draw(){if(!cur)return;var r=cur.getBoundingClientRect();box.style.left=r.left+'px';box.style.top=r.top+'px';box.style.width=r.width+'px';box.style.height=r.height+'px'}
function end(){document.removeEventListener('click',pick,true);window.removeEventListener('scroll',draw,true);box.remove();bar.remove();window.__pk=null}
window.__pk=end;
function good(c){return c.length<40&&!/^(active|open|show|hover|focus|js-)|\d{4,}/.test(c)}
function one(e){if(e.id&&good(e.id))return'#'+CSS.escape(e.id);var c=[].filter.call(e.classList,good).slice(0,3).map(function(x){return'.'+CSS.escape(x)}).join('');return e.tagName.toLowerCase()+c}
function sel(e){var s=one(e),p=e;while(document.querySelectorAll(s).length>1&&p.parentElement&&p.parentElement!==document.body&&s.split('>').length<5){if(s[0]!=='#'&&!/\./.test(s.split(' > ')[0])){var i=1,q=p;while((q=q.previousElementSibling))if(q.tagName===p.tagName)i++;s=s.replace(/^[^ ]+/,function(m){return m+':nth-of-type('+i+')'})}p=p.parentElement;s=one(p)+' > '+s}return s}
function pick(ev){ev.preventDefault();ev.stopImmediatePropagation();var k=ev.target.getAttribute&&ev.target.getAttribute('data-k');
 if(bar.contains(ev.target)){if(k==='no')end();if(k==='up'&&cur&&cur.parentElement&&cur.parentElement!==document.body){cur=cur.parentElement;draw()}if(k==='ok'&&cur){var s=sel(cur);cur.style.setProperty('display','none','important');end();window.__parus.pick('%T%',s)}return}
 cur=ev.target;draw()}
document.addEventListener('click',pick,true);window.addEventListener('scroll',draw,true)})();
